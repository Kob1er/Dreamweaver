package com.dreamweaver.mobs;

import com.dreamweaver.core.DreamBlocks;
import com.dreamweaver.core.DreamItems;
import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.dimension.ArchitectSealBlock;
import com.dreamweaver.dimension.PhantomWallBlock;
import com.dreamweaver.dimension.RiftFloorBlock;
import com.dreamweaver.state.DreamState;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Архитектор: не столько бьёт, сколько перестраивает арену под ногами. */
public final class ArchitectEntity extends HostileEntity implements GeoEntity {
    private enum Spell { COLLAPSE, WALLS, SPIKE, GRAVITY }

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
    private static final String[] ACTIONS =
            {"cast_collapse", "cast_walls", "cast_spike", "cast_gravity", "attack", "phase"};

    /** От замаха до действия заклинания. */
    private static final int CAST_TICKS = 16;
    private static final int SPIKE_TICKS = 22;
    private static final int LIFT_TICKS = 30;
    /** Столько тиков без игроков рядом, и бой сбрасывается. */
    private static final int LONELY_TICKS = 200;
    private static final double ARENA_RANGE = 32.0;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossBar bossBar = new ServerBossBar(
            Text.translatable("entity.dreamweaver.architect"), BossBar.Color.PURPLE, BossBar.Style.NOTCHED_6);
    private final List<Vec3d> spikes = new ArrayList<>();

    /** Центр пола арены и печать, из которой он вышел (null у призванного командой). */
    private BlockPos home;
    private BlockPos seal;
    private int phase = 1;
    private Spell spell;
    private int spellIn;
    private int nextSpellIn = 60;
    private int spikeIn;
    private int slamIn;
    private int shielded;
    private int meleeRest;
    private int lonely;

    public ArchitectEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 120;
        setNoGravity(true);
        setPersistent();
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 200.0)
                .add(EntityAttributes.GENERIC_ARMOR, 6.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 8.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.2)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0);
    }

    /** Вызывает босса из печати. */
    public static void summon(ServerWorld world, BlockPos seal, boolean spent, PlayerEntity caller) {
        String refusal = spent ? "spent"
                : world.getDifficulty() == Difficulty.PEACEFUL ? "peaceful"
                : !world.getEntitiesByClass(ArchitectEntity.class,
                        new Box(seal).expand(ARENA_RANGE), boss -> true).isEmpty() ? "busy"
                : null;
        if (refusal != null) {
            caller.sendMessage(Text.translatable("message.dreamweaver.seal." + refusal), true);
            return;
        }
        ArchitectEntity boss = DreamMobs.ARCHITECT.create(world);
        if (boss == null) {
            return;
        }
        boss.refreshPositionAndAngles(seal.getX() + 0.5, seal.getY() + 2.0, seal.getZ() + 0.5, 0.0f, 0.0f);
        boss.seal = seal;
        boss.home = seal.add(-3, -1, 0);
        boss.shielded = 40;
        world.spawnEntity(boss);
        boss.playSound(DreamSounds.ARCHITECT_ROAR, 3.0f, 1.0f);
    }

    private void act(String action) {
        triggerAnim("act", action);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (!isAlive() || !(getWorld() instanceof ServerWorld world)) {
            return;
        }
        if (home == null) {
            home = getBlockPos().down();
        }
        bossBar.setPercent(getHealth() / getMaxHealth());
        Vec3d center = Vec3d.ofCenter(home);
        List<ServerPlayerEntity> present = world.getPlayers(player -> !player.isSpectator() && player.isAlive()
                && player.squaredDistanceTo(center) < ARENA_RANGE * ARENA_RANGE);
        if (present.isEmpty()) {
            if (++lonely > LONELY_TICKS) {
                discard();
            }
            return;
        }
        lonely = 0;
        List<ServerPlayerEntity> targets = present.stream().filter(player -> !player.isCreative()).toList();
        ServerPlayerEntity target = null;
        for (ServerPlayerEntity player : targets) {
            if (target == null || squaredDistanceTo(player) < squaredDistanceTo(target)) {
                target = player;
            }
        }
        hover(target);
        if (shielded > 0) {
            shielded--;
        }
        if (meleeRest > 0) {
            meleeRest--;
        }
        int now = getHealth() > getMaxHealth() * 2 / 3 ? 1 : getHealth() > getMaxHealth() / 3 ? 2 : 3;
        if (now > phase) {
            enterPhase(now, targets);
        }
        spikes(world, targets);
        gravity(targets);
        if (target == null) {
            return;
        }
        if (meleeRest == 0 && squaredDistanceTo(target) < 3.2 * 3.2 && canSee(target)) {
            meleeRest = 35;
            act("attack");
            tryAttack(target);
        }
        if (spell != null) {
            if (--spellIn <= 0) {
                release(world, target, targets);
                spell = null;
            }
        } else if (--nextSpellIn <= 0) {
            // Гравитация — только со второй фазы.
            spell = Spell.values()[random.nextInt(phase >= 2 ? 4 : 3)];
            spellIn = CAST_TICKS;
            nextSpellIn = 80 - 15 * (phase - 1);
            act("cast_" + spell.name().toLowerCase(java.util.Locale.ROOT));
            playSound(DreamSounds.ARCHITECT_CAST, 2.0f, 0.9f + random.nextFloat() * 0.2f);
        }
    }

    /** Висит низко над полом и медленно сближается, не уходя за край. */
    private void hover(ServerPlayerEntity target) {
        Vec3d center = Vec3d.ofCenter(home);
        Vec3d wanted = center;
        if (target != null) {
            Vec3d from = center.subtract(target.getPos()).multiply(1.0, 0.0, 1.0);
            from = from.lengthSquared() < 0.01 ? new Vec3d(1.0, 0.0, 0.0) : from.normalize();
            wanted = target.getPos().add(from.multiply(2.6));
        }
        Vec3d flat = wanted.subtract(center).multiply(1.0, 0.0, 1.0);
        if (flat.length() > 7.0) {
            flat = flat.normalize().multiply(7.0);
        }
        Vec3d goal = new Vec3d(center.x + flat.x, home.getY() + 1.4 + Math.sin(age * 0.08) * 0.3,
                center.z + flat.z);
        Vec3d to = goal.subtract(getPos());
        double speed = 0.07 + 0.03 * phase;
        Vec3d velocity = to.length() < 0.2 ? Vec3d.ZERO : to.normalize().multiply(Math.min(speed, to.length() * 0.2));
        setVelocity(getVelocity().multiply(0.6).add(velocity.multiply(0.5)));
        if (target != null) {
            float yaw = Peeks.facing(getPos(), target.getPos());
            setYaw(yaw);
            setHeadYaw(yaw);
            setBodyYaw(yaw);
        }
    }

    private void enterPhase(int next, List<ServerPlayerEntity> targets) {
        phase = next;
        shielded = 40;
        spell = null;
        nextSpellIn = 50;
        act("phase");
        playSound(DreamSounds.ARCHITECT_ROAR, 3.0f, next == 3 ? 0.8f : 1.0f);
        lift(targets);
    }

    private void release(ServerWorld world, ServerPlayerEntity target, List<ServerPlayerEntity> targets) {
        switch (spell) {
            case COLLAPSE -> collapse(world, targets);
            case WALLS -> walls(world, target);
            case SPIKE -> mark(targets);
            case GRAVITY -> lift(targets);
        }
    }

    /** Плиты под игроками и ещё несколько наугад трескаются и проваливаются. */
    private void collapse(ServerWorld world, List<ServerPlayerEntity> targets) {
        for (ServerPlayerEntity player : targets) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    crack(world, new BlockPos(player.getBlockX() + dx, home.getY(), player.getBlockZ() + dz));
                }
            }
        }
        for (int i = 0; i < phase * 10; i++) {
            crack(world, home.add(random.nextInt(17) - 8, 0, random.nextInt(17) - 8));
        }
        playSound(DreamSounds.ARCHITECT_COLLAPSE, 2.5f, 1.0f);
    }

    private void crack(ServerWorld world, BlockPos pos) {
        if (pos.isWithinDistance(home, 10.0) && world.getBlockState(pos).isOf(Blocks.DEEPSLATE_TILES)) {
            world.setBlockState(pos, DreamBlocks.RIFT_FLOOR.getDefaultState());
            world.scheduleBlockTick(pos, DreamBlocks.RIFT_FLOOR, RiftFloorBlock.WARNING_TICKS);
        }
    }

    /** Фантомная стена между игроком и боссом; в третьей фазе ещё и за спиной. */
    private void walls(ServerWorld world, ServerPlayerEntity target) {
        double dx = getX() - target.getX();
        double dz = getZ() - target.getZ();
        Direction toward = Math.abs(dx) > Math.abs(dz)
                ? dx > 0 ? Direction.EAST : Direction.WEST
                : dz > 0 ? Direction.SOUTH : Direction.NORTH;
        wall(world, target.getBlockPos().offset(toward, 2), toward.rotateYClockwise());
        if (phase == 3) {
            wall(world, target.getBlockPos().offset(toward, -2), toward.rotateYClockwise());
        }
        playSound(DreamSounds.ARCHITECT_WALL, 2.5f, 1.0f);
    }

    private void wall(ServerWorld world, BlockPos middle, Direction side) {
        for (int w = -2; w <= 2; w++) {
            for (int h = 0; h < 3; h++) {
                BlockPos pos = middle.offset(side, w).up(h);
                if (world.isAir(pos)) {
                    world.setBlockState(pos, DreamBlocks.PHANTOM_WALL.getDefaultState());
                    world.scheduleBlockTick(pos, DreamBlocks.PHANTOM_WALL, PhantomWallBlock.LIFE_TICKS);
                }
            }
        }
    }

    /** Отмечает места, куда вот-вот ударит. */
    private void mark(List<ServerPlayerEntity> targets) {
        spikes.clear();
        for (ServerPlayerEntity player : targets) {
            spikes.add(player.getPos());
            for (int i = 1; i < phase; i++) {
                spikes.add(player.getPos().add(random.nextInt(7) - 3, 0.0, random.nextInt(7) - 3));
            }
        }
        spikeIn = SPIKE_TICKS;
    }

    private void spikes(ServerWorld world, List<ServerPlayerEntity> targets) {
        if (spikeIn <= 0) {
            return;
        }
        spikeIn--;
        for (Vec3d at : spikes) {
            world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y + 0.1, at.z, 3, 0.5, 0.0, 0.5, 0.0);
            if (spikeIn == 0) {
                world.spawnParticles(ParticleTypes.END_ROD, at.x, at.y + 1.2, at.z, 30, 0.1, 1.0, 0.1, 0.02);
            }
        }
        if (spikeIn > 0) {
            return;
        }
        for (ServerPlayerEntity player : targets) {
            boolean struck = spikes.stream().anyMatch(at -> Math.abs(player.getY() - at.y) < 3.0
                    && player.getPos().subtract(at).horizontalLengthSquared() < 1.4 * 1.4);
            if (struck && player.damage(getDamageSources().indirectMagic(this, this), 7.0f)) {
                DreamState.drainClarity(player, 4.0f);
            }
        }
        spikes.clear();
    }

    /** Переворачивает тяжесть: подбрасывает, а через полторы секунды обрушивает. */
    private void lift(List<ServerPlayerEntity> targets) {
        for (ServerPlayerEntity player : targets) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, LIFT_TICKS, 3, false, false));
        }
        slamIn = LIFT_TICKS + 2;
        playSound(DreamSounds.ARCHITECT_GRAVITY, 2.5f, 1.0f);
    }

    private void gravity(List<ServerPlayerEntity> targets) {
        if (slamIn <= 0 || --slamIn > 0) {
            return;
        }
        for (ServerPlayerEntity player : targets) {
            player.removeStatusEffect(StatusEffects.LEVITATION);
            Vec3d velocity = player.getVelocity();
            player.setVelocity(velocity.x * 0.3, -1.3, velocity.z * 0.3);
            player.velocityModified = true;
        }
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof ServerPlayerEntity player) {
            DreamState.drainClarity(player, 5.0f);
        }
        return hit;
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        // Во время появления и смены фазы неуязвим.
        return shielded == 0 && super.damage(source, amount);
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (!(getWorld() instanceof ServerWorld world)) {
            return;
        }
        bossBar.clearPlayers();
        BlockPos floor = home == null ? getBlockPos().down() : home;
        // Награда падает в середину арены, а не туда, откуда её не достать.
        reward(world, floor, new ItemStack(DreamItems.OBLIVION_KEY));
        reward(world, floor, new ItemStack(DreamItems.DREAM_SHARD, 8 + random.nextInt(9)));
        if (seal != null) {
            BlockState state = world.getBlockState(seal);
            if (state.isOf(DreamBlocks.ARCHITECT_SEAL)) {
                world.setBlockState(seal, state.with(ArchitectSealBlock.SPENT, true));
            }
        }
        for (ServerPlayerEntity player : world.getPlayers(
                near -> near.squaredDistanceTo(Vec3d.ofCenter(floor)) < ARENA_RANGE * ARENA_RANGE)) {
            player.removeStatusEffect(StatusEffects.LEVITATION);
            DreamState.drainClarity(player, -30.0f);
            player.sendMessage(Text.translatable("message.dreamweaver.architect_defeated"), false);
        }
    }

    private static void reward(ServerWorld world, BlockPos floor, ItemStack stack) {
        ItemEntity item = new ItemEntity(world, floor.getX() + 0.5, floor.getY() + 1.5, floor.getZ() + 0.5,
                stack, 0.0, 0.1, 0.0);
        item.setNeverDespawn();
        world.spawnEntity(item);
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        bossBar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        bossBar.removePlayer(player);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (home != null) {
            nbt.putLong("Home", home.asLong());
        }
        if (seal != null) {
            nbt.putLong("Seal", seal.asLong());
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        home = nbt.contains("Home", NbtElement.LONG_TYPE) ? BlockPos.fromLong(nbt.getLong("Home")) : null;
        seal = nbt.contains("Seal", NbtElement.LONG_TYPE) ? BlockPos.fromLong(nbt.getLong("Seal")) : null;
        // Загрузка из сохранения значит, что арену покидали: бой начинается заново.
        setHealth(getMaxHealth());
        phase = 1;
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return DreamSounds.ARCHITECT_AMBIENT;
    }

    @Override
    public int getMinAmbientSoundDelay() {
        return 100;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DreamSounds.ARCHITECT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DreamSounds.ARCHITECT_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "base", 5,
                state -> state.setAndContinue(isDead() ? DEATH : IDLE)));
        AnimationController<ArchitectEntity> actions =
                new AnimationController<>(this, "act", 3, state -> PlayState.STOP);
        for (String action : ACTIONS) {
            actions.triggerableAnim(action, RawAnimation.begin().thenPlay(action));
        }
        controllers.add(actions);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
