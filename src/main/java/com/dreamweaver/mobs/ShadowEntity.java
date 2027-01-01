package com.dreamweaver.mobs;

import com.dreamweaver.core.DreamSounds;
import com.dreamweaver.state.Tension;
import java.util.UUID;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Тень: приходит наяву за тем, кто вынес слишком много. Тает на свету, добычи не оставляет. */
public final class ShadowEntity extends HostileEntity implements GeoEntity {
    private static final TrackedData<Boolean> FADING =
            DataTracker.registerData(ShadowEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation CRAWL = RawAnimation.begin().thenLoop("crawl");
    private static final RawAnimation EMERGE = RawAnimation.begin().thenPlayAndHold("emerge");
    private static final RawAnimation DISSOLVE = RawAnimation.begin().thenPlayAndHold("dissolve");
    private static final RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");

    private static final int EMERGE_TICKS = 30;
    private static final int FADE_TICKS = 20;
    /** При таком блочном свете Тень рассеивается. */
    private static final int BURNING_LIGHT = 12;

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    /** За кем пришла; null у призванных командой. */
    private UUID owner;
    private int fadeTicks;

    public ShadowEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 24.0)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 5.0)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 40.0);
    }

    static boolean isPrey(PlayerEntity player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator();
    }

    UUID getOwnerId() {
        return owner;
    }

    void setOwner(PlayerEntity player) {
        owner = player.getUuid();
    }

    public boolean isFading() {
        return dataTracker.get(FADING);
    }

    @Override
    protected void initDataTracker() {
        super.initDataTracker();
        dataTracker.startTracking(FADING, false);
    }

    @Override
    protected void initGoals() {
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.add(5, new WanderAroundFarGoal(this, 0.5));
        goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 16.0f));
    }

    @Override
    protected void mobTick() {
        super.mobTick();
        if (isFading()) {
            getNavigation().stop();
            setTarget(null);
            if (--fadeTicks <= 0) {
                discard();
            }
            return;
        }
        if (age < EMERGE_TICKS) {
            // Ещё поднимается из пола.
            getNavigation().stop();
            setTarget(null);
            return;
        }
        if (age % 10 == 0) {
            if (banished()) {
                fade();
            } else {
                setTarget(findPrey());
            }
        }
    }

    /** Свет, оберег, день или потерянный хозяин. */
    private boolean banished() {
        World world = getWorld();
        BlockPos pos = getBlockPos();
        if (world.getLightLevel(LightType.BLOCK, pos) >= BURNING_LIGHT
                || world.getLightLevel(LightType.BLOCK, pos.up()) >= BURNING_LIGHT) {
            return true;
        }
        if (age % 40 == 0 && Wards.catcherNear(world, pos)) {
            return true;
        }
        if (owner == null) {
            return false;
        }
        if (!(world.getPlayerByUuid(owner) instanceof ServerPlayerEntity player) || !isPrey(player)
                || squaredDistanceTo(player) > 64.0 * 64.0) {
            return true;
        }
        // Дневной свет прогоняет Тень, пока завеса не прорвана.
        return world.isDay() && world.isSkyVisible(pos) && Tension.tier(player) < 3;
    }

    private PlayerEntity findPrey() {
        if (owner != null) {
            return getWorld().getPlayerByUuid(owner);
        }
        PlayerEntity best = null;
        for (PlayerEntity player : getWorld().getPlayers()) {
            if (isPrey(player) && squaredDistanceTo(player) < 32.0 * 32.0
                    && (best == null || squaredDistanceTo(player) < squaredDistanceTo(best))) {
                best = player;
            }
        }
        return best;
    }

    private void fade() {
        fadeTicks = FADE_TICKS;
        dataTracker.set(FADING, true);
        playSound(DreamSounds.SHADOW_DISSOLVE, 1.0f, 0.9f + random.nextFloat() * 0.2f);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        return !isFading() && super.damage(source, amount);
    }

    @Override
    public boolean tryAttack(Entity target) {
        if (isFading()) {
            return false;
        }
        triggerAnim("attack", "attack");
        playSound(DreamSounds.SHADOW_ATTACK, 1.2f, 0.9f + random.nextFloat() * 0.2f);
        boolean hit = super.tryAttack(target);
        if (hit && target instanceof PlayerEntity player) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 120, 0));
        }
        return hit;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (owner != null) {
            nbt.putUuid("Owner", owner);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        owner = nbt.containsUuid("Owner") ? nbt.getUuid("Owner") : null;
    }

    @Override
    public boolean handleFallDamage(float fallDistance, float damageMultiplier, DamageSource damageSource) {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return DreamSounds.SHADOW_IDLE;
    }

    @Override
    public int getMinAmbientSoundDelay() {
        return 90;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DreamSounds.SHADOW_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DreamSounds.SHADOW_DISSOLVE;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "base", 4, state -> {
            if (isDead() || isFading()) {
                return state.setAndContinue(DISSOLVE);
            }
            if (age < EMERGE_TICKS) {
                return state.setAndContinue(EMERGE);
            }
            return state.setAndContinue(state.isMoving() ? CRAWL : IDLE);
        }));
        controllers.add(new AnimationController<>(this, "attack", 2, state -> PlayState.STOP)
                .triggerableAnim("attack", ATTACK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
