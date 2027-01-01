package com.dreamweaver.mobs;

import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.state.DreamState;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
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
import net.minecraft.util.UseAction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Сомнабула: слепа, бродит во сне и идёт на звук. Крадущегося не слышит, пока не наткнётся. */
public final class SomnambulaEntity extends HostileEntity implements GeoEntity {
    public static final int WANDER = 0;
    public static final int LISTEN = 1;
    public static final int INVESTIGATE = 2;
    public static final int CHASE = 3;

    private static final TrackedData<Integer> MODE =
            DataTracker.registerData(SomnambulaEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
    private static final RawAnimation LISTENING = RawAnimation.begin().thenLoop("listen");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");

    private static final float CHASE_ALARM = 2.5f;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    /** Где игроки были на прошлой проверке: так определяются шаги. */
    private final Map<UUID, Vec3d> positions = new HashMap<>();
    private BlockPos heard;
    private PlayerEntity culprit;
    private float alarm;
    private int silence;
    private int listenTicks;
    private int attackCooldown;
    private int lastNoiseAge = -100;
    private float lastLoudness;
    private int lastAlertAge = -100;

    public SomnambulaEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 8;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 30.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.22)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 6.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(MODE, WANDER);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new HuntByEarGoal());
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.6));
    }

    public int getMode() {
        return dataTracker.get(MODE);
    }

    private void setMode(int mode) {
        dataTracker.set(MODE, mode);
    }

    /** Услышанный звук. Чем он громче и чаще, тем скорее сомнабула бросится. */
    public void hear(BlockPos pos, Entity source, float loudness) {
        if (!isAlive() || source instanceof PlayerEntity player && (player.isCreative() || player.isSpectator())) {
            return;
        }
        heard = pos;
        silence = 0;
        if (source instanceof PlayerEntity player) {
            culprit = player;
        }
        // Одно действие часто даёт несколько событий подряд: считаем только самое громкое.
        boolean fresh = age - lastNoiseAge >= 8;
        float added = fresh ? loudness : Math.max(0.0f, loudness - lastLoudness);
        if (added > 0.0f) {
            lastNoiseAge = age;
            lastLoudness = loudness;
            alarm = Math.min(alarm + added, CHASE_ALARM + 2.0f);
        }
        if (getMode() == WANDER) {
            setMode(LISTEN);
            listenTicks = 30;
            lastAlertAge = age;
            playSound(DreamSounds.SOMNAMBULA_ALERT, 1.2f, 1.0f);
        } else if (getMode() != CHASE && alarm < CHASE_ALARM && loudness >= 1.0f && age - lastAlertAge > 40) {
            // Уже насторожена, но подаёт голос на новый громкий звук: видно, что услышала.
            lastAlertAge = age;
            playSound(DreamSounds.SOMNAMBULA_ALERT, 1.2f, 1.1f);
        } else if (getMode() != CHASE && alarm >= CHASE_ALARM) {
            setMode(CHASE);
            playSound(DreamSounds.SOMNAMBULA_SCREAM, 1.8f, 1.0f);
        }
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        Leak.expire(this);
        if (age % 4 != 0) {
            return;
        }
        alarm = Math.max(0.0f, alarm - 0.1f);
        for (PlayerEntity player : getWorld().getPlayers()) {
            double distance = distanceTo(player);
            if (distance > 20.0 || player.isCreative() || player.isSpectator() || !player.isAlive()) {
                positions.remove(player.getUuid());
                continue;
            }
            Vec3d previous = positions.put(player.getUuid(), player.getPos());
            UseAction action = player.getActiveItem().getUseAction();
            boolean chewing = player.isUsingItem() && (action == UseAction.EAT || action == UseAction.DRINK);
            if (distance < 1.4) {
                hear(player.getBlockPos(), player, 2.0f);
            } else if (chewing && distance <= 12.0) {
                hear(player.getBlockPos(), player, 0.5f);
            } else if (previous != null && !player.isSneaking()
                    && player.getPos().subtract(previous).horizontalLengthSquared() > 0.06
                    && distance <= (player.isSprinting() ? 18.0 : 10.0)) {
                hear(player.getBlockPos(), player, player.isSprinting() ? 1.0f : 0.5f);
            }
        }
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean hurt = super.damage(source, amount);
        if (hurt && !getWorld().isClient && source.getAttacker() instanceof PlayerEntity player) {
            hear(player.getBlockPos(), player, CHASE_ALARM);
        }
        return hurt;
    }

    @Override
    public boolean tryAttack(Entity target) {
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof ServerPlayerEntity player) {
            DreamState.drainClarity(player, 6.0f);
        }
        return hit;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return getMode() == WANDER ? DreamSounds.SOMNAMBULA_AMBIENT : null;
    }

    @Override
    public int getMinAmbientSoundDelay() {
        return 120;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DreamSounds.SOMNAMBULA_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DreamSounds.SOMNAMBULA_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(DreamSounds.SOMNAMBULA_STEP, getMode() == CHASE ? 0.8f : 0.35f, 0.9f + random.nextFloat() * 0.2f);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "base", 5, state -> {
            if (getMode() == LISTEN) {
                return state.setAndContinue(LISTENING);
            }
            if (state.isMoving()) {
                return state.setAndContinue(getMode() == CHASE ? RUN : WALK);
            }
            return state.setAndContinue(IDLE);
        }));
        controllers.add(new AnimationController<>(this, "attack", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }

    /** Прислушаться, дойти до звука, а при шуме броситься. */
    private final class HuntByEarGoal extends Goal {
        private HuntByEarGoal() {
            setControls(EnumSet.of(Control.MOVE, Control.LOOK));
        }

        @Override
        public boolean canStart() {
            return getMode() != WANDER;
        }

        @Override
        public boolean shouldRunEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            setMode(WANDER);
            getNavigation().stop();
            culprit = null;
            heard = null;
        }

        @Override
        public void tick() {
            silence++;
            if (attackCooldown > 0) {
                attackCooldown--;
            }
            if (heard == null) {
                setMode(WANDER);
                return;
            }
            getLookControl().lookAt(heard.getX() + 0.5, heard.getY() + 1.0, heard.getZ() + 0.5);
            if (culprit != null && culprit.isAlive() && !culprit.isCreative() && culprit.getWorld() == getWorld()
                    && getMode() != LISTEN && squaredDistanceTo(culprit) <= 4.5 && canSee(culprit)) {
                if (attackCooldown == 0) {
                    attackCooldown = 20;
                    triggerAnim("attack", "attack");
                    tryAttack(culprit);
                }
            }
            switch (getMode()) {
                case LISTEN -> {
                    getNavigation().stop();
                    if (--listenTicks <= 0) {
                        setMode(INVESTIGATE);
                    }
                }
                case INVESTIGATE -> {
                    moveToNoise(1.0);
                    if (silence > 160 || silence > 20 && getBlockPos().isWithinDistance(heard, 2.0)) {
                        setMode(WANDER);
                    }
                }
                case CHASE -> {
                    moveToNoise(1.55);
                    if (silence > 50) {
                        alarm = 0.0f;
                        listenTicks = 40;
                        setMode(LISTEN);
                    }
                }
                default -> {
                }
            }
        }

        private void moveToNoise(double speed) {
            if (age % 5 == 0) {
                BlockPos goal = standBy(heard);
                getNavigation().startMovingTo(goal.getX() + 0.5, goal.getY(), goal.getZ() + 0.5, speed);
            }
        }

        /** Шум из двери или сундука: идти надо не в сам блок, а к нему, со своей стороны. */
        private BlockPos standBy(BlockPos noise) {
            if (getWorld().getBlockState(noise).getCollisionShape(getWorld(), noise).isEmpty()) {
                return noise;
            }
            BlockPos best = noise;
            double closest = Double.MAX_VALUE;
            for (Direction side : Direction.Type.HORIZONTAL) {
                BlockPos floor = Spots.findFloor(getWorld(), noise.offset(side), 2);
                if (floor != null) {
                    double distance = squaredDistanceTo(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5);
                    if (distance < closest) {
                        closest = distance;
                        best = floor;
                    }
                }
            }
            return best;
        }
    }
}
