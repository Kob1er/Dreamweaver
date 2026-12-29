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

/** Лик: неподвижен, пока на него смотрят. Отвернулся — он уже ближе. */
public final class LikEntity extends HostileEntity implements GeoEntity {
    /** Застывшие позы; последняя — удар. */
    public static final int STRIKE_STANCE = 4;

    private static final TrackedData<Integer> STANCE =
            DataTracker.registerData(LikEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final RawAnimation[] STANCES = new RawAnimation[STRIKE_STANCE + 1];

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
        return MathHelper.clamp(dataTracker.get(STANCE), 0, STRIKE_STANCE);
    }

    public void setStance(int stance) {
        dataTracker.set(STANCE, stance);
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (cooldown > 0) {
            cooldown--;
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
            if (seenBy(player)) {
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
            return;
        }
        wasWatched = false;
        if (prey == null || cooldown > 0 || ++unwatched < STEP_DELAY) {
            return;
        }
        unwatched = 0;
        if (retreating) {
            // Ударил и ушёл вглубь сна.
            if (!moveNear(prey, 20.0 + random.nextInt(10))) {
                discard();
            }
            retreating = false;
            cooldown = 60;
            return;
        }
        double distance = distanceTo(prey);
        if (distance <= REACH && canSee(prey)) {
            strike(prey);
        } else {
            moveNear(prey, Math.max(1.8, distance - 5.0 - random.nextInt(4)));
        }
    }

    private boolean seenBy(PlayerEntity player) {
        Vec3d feet = getPos();
        return LikSight.sees(player, feet.add(0.0, 0.3, 0.0)) || LikSight.sees(player, feet.add(0.0, 1.5, 0.0))
                || LikSight.sees(player, feet.add(0.0, 2.6, 0.0));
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
            if (floor == null || LikSight.anyoneSees(getWorld(), Vec3d.ofBottomCenter(floor))) {
                continue;
            }
            refreshPositionAndAngles(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, getYaw(), 0.0f);
            face(prey);
            setStance(random.nextInt(STRIKE_STANCE));
            playSound(DreamSounds.LIK_MOVE, 0.8f, 0.9f + random.nextFloat() * 0.2f);
            return true;
        }
        return false;
    }

    private void face(Entity target) {
        float yaw = (float) (MathHelper.atan2(target.getZ() - getZ(), target.getX() - getX())
                * 180.0 / Math.PI) - 90.0f;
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
