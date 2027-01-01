package com.dreamweaver.mobs;

import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.state.DreamState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Шептун: не нападает. Вьётся за спиной, обманывает слух и тянет Ясность. */
public final class SheptunEntity extends HostileEntity implements GeoEntity {
    private static final RawAnimation FLOAT = RawAnimation.begin().thenLoop("float");
    private static final RawAnimation CHATTER = RawAnimation.begin().thenPlay("chatter");
    private static final double PULL_RANGE = 14.0;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private int trickIn = 60;
    private int stepsLeft;
    private Vec3d stepAt = Vec3d.ZERO;
    private int fleeing;
    private int fleeRest;
    private int lost;

    public SheptunEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 6;
        setNoGravity(true);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 10.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.25)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        Leak.expire(this);
        ServerPlayerEntity prey = findPrey();
        if (fleeing > 0) {
            fleeing--;
        }
        if (fleeRest > 0) {
            fleeRest--;
        }
        if (prey == null) {
            setVelocity(getVelocity().multiply(0.8));
            return;
        }
        drift(prey);
        if (age % 20 == 0 && squaredDistanceTo(prey) < PULL_RANGE * PULL_RANGE) {
            DreamState.drainClarity(prey, 0.5f);
        }
        if (stepsLeft > 0 && age % 7 == 0) {
            stepsLeft--;
            // Шаги приближаются к спине.
            stepAt = stepAt.add(prey.getPos().subtract(stepAt).multiply(0.22));
            whisperTo(prey, SoundEvents.BLOCK_STONE_STEP, stepAt, 0.7f, 0.9f);
        }
        if (--trickIn <= 0) {
            trickIn = 60 + random.nextInt(80);
            trick(prey);
        }
    }

    private ServerPlayerEntity findPrey() {
        ServerPlayerEntity best = null;
        for (PlayerEntity player : getWorld().getPlayers()) {
            if (player instanceof ServerPlayerEntity serverPlayer && !player.isCreative() && !player.isSpectator()
                    && player.isAlive() && squaredDistanceTo(player) < 40.0 * 40.0
                    && (best == null || squaredDistanceTo(player) < squaredDistanceTo(best))) {
                best = serverPlayer;
            }
        }
        return best;
    }

    /** Держится в нескольких блоках за спиной, а если подойти, отлетает. */
    private void drift(ServerPlayerEntity prey) {
        Vec3d look = prey.getRotationVec(1.0f);
        Vec3d flat = new Vec3d(look.x, 0.0, look.z);
        flat = flat.lengthSquared() < 0.01 ? new Vec3d(0.0, 0.0, 1.0) : flat.normalize();
        Vec3d side = new Vec3d(flat.z, 0.0, -flat.x);
        Vec3d target = prey.getPos()
                .subtract(flat.multiply(5.0))
                .add(side.multiply(Math.sin(age * 0.045) * 2.5))
                .add(0.0, 1.9 + Math.sin(age * 0.11) * 0.4, 0.0);
        double speed = 0.2;
        if (fleeRest == 0 && squaredDistanceTo(prey) < 3.5 * 3.5) {
            fleeing = 20;
            fleeRest = 80;
            playSound(DreamSounds.SHEPTUN_LAUGH, 0.9f, 0.9f + random.nextFloat() * 0.3f);
        }
        if (fleeing > 0) {
            Vec3d away = getPos().subtract(prey.getPos());
            target = getPos().add(away.x, 1.5, away.z);
            speed = 0.26;
        }
        Vec3d to = target.subtract(getPos());
        double distance = to.length();
        Vec3d wanted = distance < 0.3 ? Vec3d.ZERO : to.multiply(Math.min(speed, distance * 0.2) / distance);
        if (horizontalCollision) {
            wanted = wanted.add(0.0, 0.15, 0.0);
        }
        setVelocity(getVelocity().multiply(0.6).add(wanted.multiply(0.5)));

        float yaw = Peeks.facing(getPos(), prey.getPos());
        setYaw(yaw);
        setHeadYaw(yaw);
        setBodyYaw(yaw);

        // Застрял за стеной или безнадёжно отстал: появляется рядом.
        lost = squaredDistanceTo(prey) > 18.0 * 18.0 || horizontalCollision ? lost + 1 : 0;
        if (lost > 100) {
            lost = 0;
            BlockPos near = BlockPos.ofFloored(prey.getPos().subtract(flat.multiply(5.0)).add(0.0, 2.0, 0.0));
            if (getWorld().isAir(near)) {
                refreshPositionAndAngles(near, yaw, 0.0f);
            }
        }
    }

    /** Ложный звук, который слышит только жертва. */
    private void trick(ServerPlayerEntity prey) {
        double angle = random.nextDouble() * Math.PI * 2;
        double distance = 3.0 + random.nextDouble() * 5.0;
        Vec3d at = prey.getPos().add(Math.cos(angle) * distance, random.nextDouble() * 2.0,
                Math.sin(angle) * distance);
        switch (random.nextInt(7)) {
            case 0 -> whisperTo(prey, SoundEvents.ENTITY_CREEPER_PRIMED, at, 1.0f, 0.5f);
            case 1 -> whisperTo(prey, SoundEvents.BLOCK_GLASS_BREAK, at, 1.0f, 0.9f);
            case 2 -> {
                stepsLeft = 5;
                stepAt = prey.getPos().subtract(prey.getRotationVec(1.0f).multiply(9.0));
            }
            case 3 -> whisperTo(prey, SoundEvents.BLOCK_CHEST_OPEN, at, 0.9f, 0.9f);
            case 4 -> whisperTo(prey, SoundEvents.BLOCK_WOODEN_DOOR_OPEN, at, 0.9f, 0.8f);
            case 5 -> whisperTo(prey, SoundEvents.ENTITY_ZOMBIE_AMBIENT, at, 0.8f, 0.8f);
            default -> whisperTo(prey, DreamSounds.WHISPER, at, 0.9f, 1.0f);
        }
        triggerAnim("chatter", "chatter");
    }

    private void whisperTo(ServerPlayerEntity prey, SoundEvent sound, Vec3d at, float volume, float pitch) {
        prey.networkHandler.sendPacket(new PlaySoundS2CPacket(Registries.SOUND_EVENT.getEntry(sound),
                SoundCategory.HOSTILE, at.x, at.y, at.z, volume, pitch, random.nextLong()));
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return DreamSounds.SHEPTUN_IDLE;
    }

    @Override
    public int getMinAmbientSoundDelay() {
        return 60;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DreamSounds.SHEPTUN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DreamSounds.SHEPTUN_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "base", 5, state -> state.setAndContinue(FLOAT)));
        controllers.add(new AnimationController<>(this, "chatter", 2, state -> PlayState.STOP)
                .triggerableAnim("chatter", CHATTER));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
