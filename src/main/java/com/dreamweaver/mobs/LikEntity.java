package com.dreamweaver.mobs;

import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.state.DreamState;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Лик: неподвижен, пока на него смотрят. Выглядывает из укрытий, а потом подходит. */
public final class LikEntity extends HostileEntity implements GeoEntity {
    /** Застывшие позы: 0–3 обычные, дальше удар и выглядывания. */
    public static final int STRIKE_STANCE = 4;
    public static final int PEEK_LEFT_STANCE = 5;
    public static final int PEEK_RIGHT_STANCE = 6;
    public static final int WINDOW_STANCE = 7;

    private static final TrackedData<Integer> STANCE =
            DataTracker.registerData(LikEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final RawAnimation[] STANCES = new RawAnimation[WINDOW_STANCE + 1];

    static {
        for (int i = 0; i < STANCES.length; i++) {
            STANCES[i] = RawAnimation.begin().thenLoop("stance" + i);
        }
    }

    private static final int STEP_DELAY = 8;
    private static final double REACH = 2.6;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private int unwatched;
    private int cooldown;
    private boolean retreating;
    private boolean wasWatched;
    private int peeksLeft = 3;
    private boolean peeking;
    private int seenTicks;
    private int searchPause;

    public LikEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 12;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 40.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.0)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 7.0)
                .add(EntityAttributes.GENERIC_KNOCKBACK_RESISTANCE, 1.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(STANCE, 0);
    }

    public int getStance() {
        return MathHelper.clamp(dataTracker.get(STANCE), 0, WINDOW_STANCE);
    }

    public void setStance(int stance) {
        dataTracker.set(STANCE, stance);
    }

    /** Где окажется голова Лика, стоящего в этой позе. */
    static Vec3d headPoint(Vec3d feet, float yaw, int stance) {
        double radians = Math.toRadians(yaw);
        Vec3d forward = new Vec3d(-Math.sin(radians), 0.0, Math.cos(radians));
        Vec3d left = new Vec3d(forward.z, 0.0, -forward.x);
        return switch (stance) {
            case PEEK_LEFT_STANCE -> feet.add(left.multiply(0.65)).add(0.0, 2.45, 0.0);
            case PEEK_RIGHT_STANCE -> feet.add(left.multiply(-0.65)).add(0.0, 2.45, 0.0);
            case WINDOW_STANCE -> feet.add(forward.multiply(0.3)).add(0.0, 1.85, 0.0);
            default -> feet.add(0.0, 2.6, 0.0);
        };
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (cooldown > 0) {
            cooldown--;
        }
        if (searchPause > 0) {
            searchPause--;
        }
        ServerPlayerEntity prey = null;
        boolean watched = false;
        for (PlayerEntity player : getWorld().getPlayers()) {
            if (!(player instanceof ServerPlayerEntity serverPlayer) || player.isCreative() || player.isSpectator()
                    || !player.isAlive() || squaredDistanceTo(player) > 48.0 * 48.0) {
                continue;
            }
            if (prey == null || squaredDistanceTo(player) < squaredDistanceTo(prey)) {
                prey = serverPlayer;
            }
        }
        for (PlayerEntity player : getWorld().getPlayers()) {
            if (LikSight.seen(player, getPos(), getYaw(), getStance())) {
                watched = true;
                // Долго смотреть на него тоже нельзя: тает Ясность.
                if (age % 10 == 0 && player instanceof ServerPlayerEntity serverPlayer
                        && squaredDistanceTo(player) < 24.0 * 24.0) {
                    DreamState.drainClarity(serverPlayer, 0.25f);
                }
            }
        }
        if (watched) {
            if (!wasWatched && prey != null && distanceTo(prey) < 16.0f) {
                playSound(DreamSounds.LIK_NOTICE, 0.9f, 1.0f);
            }
            wasWatched = true;
            unwatched = 0;
            seenTicks++;
            return;
        }
        wasWatched = false;
        if (prey == null || cooldown > 0) {
            return;
        }
        unwatched++;
        double distance = distanceTo(prey);
        if (!retreating && unwatched >= STEP_DELAY && distance <= REACH && canSee(prey)) {
            unwatched = 0;
            strike(prey);
            return;
        }
        if (retreating) {
            // Ударил и ушёл вглубь сна, чтобы снова начать подглядывать.
            if (unwatched < STEP_DELAY) {
                return;
            }
            unwatched = 0;
            if (!moveNear(prey, 20.0 + random.nextInt(10))) {
                discard();
            }
            retreating = false;
            peeking = false;
            peeksLeft = 2 + random.nextInt(3);
            cooldown = 60;
            return;
        }
        // Выглянул, но его ещё не заметили: ждёт до десяти секунд.
        if (peeking && seenTicks == 0 && unwatched < 200) {
            return;
        }
        if (unwatched < (peeking ? 12 : STEP_DELAY)) {
            return;
        }
        unwatched = 0;
        if (peeksLeft > 0 && searchPause == 0) {
            if (peek(prey)) {
                return;
            }
            searchPause = 40;
        }
        // Прятаться не за чем или насмотрелся: идёт на жертву.
        peeking = false;
        moveNear(prey, Math.max(1.8, distance - 5.0 - random.nextInt(4)));
    }

    /** Перебирается в укрытие и выглядывает оттуда. */
    private boolean peek(ServerPlayerEntity prey) {
        Peeks.Spot spot = Peeks.find(getWorld(), prey, random);
        if (spot == null) {
            return false;
        }
        place(spot.floor(), spot.yaw(), spot.stance());
        peeking = true;
        seenTicks = 0;
        peeksLeft--;
        if (LikSight.throughWindow(getWorld(), prey.getEyePos(), headPoint(getPos(), getYaw(), getStance()))) {
            // Костяшками по стеклу, чтобы обернулся.
            playSound(DreamSounds.LIK_TAP, 1.2f, 0.95f + random.nextFloat() * 0.1f);
        } else {
            playSound(DreamSounds.LIK_MOVE, 0.45f, 0.8f + random.nextFloat() * 0.2f);
        }
        return true;
    }

    private void place(BlockPos floor, float yaw, int stance) {
        refreshPositionAndAngles(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, yaw, 0.0f);
        setHeadYaw(yaw);
        setBodyYaw(yaw);
        setStance(stance);
    }

    private void strike(ServerPlayerEntity prey) {
        setStance(STRIKE_STANCE);
        face(prey);
        playSound(DreamSounds.LIK_STRIKE, 1.6f, 1.0f);
        if (tryAttack(prey)) {
            DreamState.drainClarity(prey, 10.0f);
        }
        retreating = true;
        cooldown = 40;
    }

    /** Переносит на заданное расстояние от жертвы туда, где этого никто не увидит. */
    private boolean moveNear(ServerPlayerEntity prey, double distance) {
        double base = Math.atan2(getZ() - prey.getZ(), getX() - prey.getX());
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = base + (random.nextDouble() - 0.5) * attempt * 0.4;
            BlockPos floor = Spots.findFloor(getWorld(), BlockPos.ofFloored(
                    prey.getX() + Math.cos(angle) * distance, prey.getY() + 4.0,
                    prey.getZ() + Math.sin(angle) * distance), 10);
            if (floor == null) {
                continue;
            }
            Vec3d feet = Vec3d.ofBottomCenter(floor);
            float yaw = Peeks.facing(feet, prey.getPos());
            int stance = random.nextInt(STRIKE_STANCE);
            if (LikSight.anyoneSees(getWorld(), feet, yaw, stance)) {
                continue;
            }
            place(floor, yaw, stance);
            playSound(DreamSounds.LIK_MOVE, 0.8f, 0.9f + random.nextFloat() * 0.2f);
            return true;
        }
        return false;
    }

    private void face(Entity target) {
        float yaw = Peeks.facing(getPos(), target.getPos());
        setYaw(yaw);
        setHeadYaw(yaw);
        setBodyYaw(yaw);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DreamSounds.LIK_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DreamSounds.LIK_DEATH;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "stance", 0,
                state -> state.setAndContinue(STANCES[getStance()])));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
