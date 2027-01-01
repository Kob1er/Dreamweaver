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
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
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
import software.bernie.geckolib.core.object.PlayState;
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

    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
    /** Действия и позы, для которых они нарисованы в lik.animation.json. */
    private static final String[] ACTIONS = {
        "twitch:0123", "reach:0123", "rise:0123", "sink:01237", "flinch:01234567",
        "beckon:567", "duck:56", "knock:7", "scratch:7", "strike:4"};

    /** Столько тиков Лик уходит в укрытие, прежде чем переместиться. */
    private static final int HIDE_TICKS = 12;
    /** Ответ на удар: столько тиков до урона, из них последние — замах. */
    private static final int COUNTER_TICKS = 15;
    private static final int AMBUSH_TICKS = 30;
    private static final int SWING_TICKS = 5;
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
    private int hideIn;
    private int actIn = 40;
    private int hitsTaken;
    /** Кто ударил и кому сейчас отвечает. */
    private ServerPlayerEntity attacker;
    private int counterIn;
    private int counterRest;
    private int ambushIn;
    private int ambushRest;
    private boolean risePending;

    public LikEntity(EntityType<? extends HostileEntity> type, World world) {
        super(type, world);
        experiencePoints = 12;
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 80.0)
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

    /** Разовое движение в текущей позе. Работает и на сервере, и у клиентского фантома. */
    public void act(String action) {
        int stance = getStance();
        for (String entry : ACTIONS) {
            if (entry.startsWith(action + ":") && entry.indexOf('0' + stance, action.length()) >= 0) {
                triggerAnim("act", action + stance);
                return;
            }
        }
    }

    /** Прячется на виду: за угол или вниз. Потом объявится в другом месте. */
    private void hide() {
        act(getStance() == PEEK_LEFT_STANCE || getStance() == PEEK_RIGHT_STANCE ? "duck" : "sink");
        playSound(DreamSounds.LIK_MOVE, 0.5f, 0.7f);
        hideIn = HIDE_TICKS;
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
        if (!isAlive()) {
            return;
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
        if (hideIn > 0) {
            if (--hideIn == 0) {
                relocate(prey);
            }
            return;
        }
        if (counterRest > 0) {
            counterRest--;
        }
        if (ambushRest > 0) {
            ambushRest--;
        }
        // Ответ на удар важнее всего: тут взгляд его уже не держит.
        if (counterIn > 0) {
            counter();
            return;
        }
        if (ambushIn > 0) {
            ambush();
            return;
        }
        if (watched) {
            if (!wasWatched && prey != null && distanceTo(prey) < 16.0f) {
                playSound(DreamSounds.LIK_NOTICE, 0.9f, 1.0f);
            }
            wasWatched = true;
            unwatched = 0;
            seenTicks++;
            perform();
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
            // У окна напоминает о себе стуком.
            if (getStance() == WINDOW_STANCE && unwatched % 60 == 0) {
                act("knock");
                playSound(DreamSounds.LIK_TAP, 1.2f, 0.95f + random.nextFloat() * 0.1f);
            }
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

    /** Пока на него смотрят: он не сходит с места, но и не совсем неподвижен. */
    private void perform() {
        if (retreating) {
            return;
        }
        if (peeking) {
            if (seenTicks == 20) {
                if (getStance() == WINDOW_STANCE) {
                    switch (random.nextInt(3)) {
                        case 0 -> act("scratch");
                        case 1 -> act("beckon");
                        default -> {
                            act("knock");
                            playSound(DreamSounds.LIK_TAP, 1.0f, 0.9f);
                        }
                    }
                } else {
                    act("beckon");
                }
            }
            if (seenTicks >= 70) {
                hide();
            }
        } else if (getStance() < STRIKE_STANCE) {
            if (risePending) {
                risePending = false;
                actIn = 60;
                act("rise");
            } else if (--actIn <= 0) {
                actIn = 50 + random.nextInt(70);
                act(random.nextBoolean() ? "twitch" : "reach");
            }
        }
    }

    private void relocate(ServerPlayerEntity prey) {
        if (prey == null) {
            return;
        }
        peeking = false;
        if (peeksLeft > 0 && peek(prey)) {
            return;
        }
        if (!moveNear(prey, 14.0 + random.nextInt(8))) {
            discard();
        }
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
        act("strike");
        peeking = false;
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
            risePending = true;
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
    public boolean damage(DamageSource source, float amount) {
        boolean hurt = super.damage(source, amount);
        if (hurt && !getWorld().isClient && isAlive()) {
            if (source.getAttacker() instanceof ServerPlayerEntity player && !player.isSpectator()) {
                answer(player);
            } else {
                act("flinch");
            }
        }
        return hurt;
    }

    /** На удар вблизи бьёт в ответ, на третий или на выстрел издалека заходит за спину. */
    private void answer(ServerPlayerEntity player) {
        attacker = player;
        hideIn = 0;
        hitsTaken++;
        face(player);
        act("flinch");
        boolean far = squaredDistanceTo(player) > 5.0 * 5.0;
        if ((far || hitsTaken >= 3) && ambushRest == 0 && ambushIn == 0 && blackout(player)) {
            hitsTaken = 0;
            counterIn = 0;
        } else if (!far && counterRest == 0 && counterIn == 0 && ambushIn == 0) {
            counterIn = COUNTER_TICKS;
            counterRest = 40;
        }
    }

    /** Замах и удар в ответ. */
    private void counter() {
        counterIn--;
        if (attacker == null || !attacker.isAlive() || attacker.getWorld() != getWorld()) {
            counterIn = 0;
            return;
        }
        if (counterIn == SWING_TICKS) {
            setStance(STRIKE_STANCE);
            face(attacker);
            act("strike");
            playSound(DreamSounds.LIK_STRIKE, 1.4f, 1.15f);
        } else if (counterIn == 0) {
            hit(attacker);
        }
    }

    /** Свет гаснет, а Лик уже за спиной. */
    private boolean blackout(ServerPlayerEntity player) {
        Vec3d look = player.getRotationVec(1.0f);
        Vec3d back = new Vec3d(look.x, 0.0, look.z);
        if (back.lengthSquared() < 0.01) {
            return false;
        }
        back = back.normalize().multiply(-1.8);
        BlockPos floor = Spots.findFloor(getWorld(), BlockPos.ofFloored(
                player.getX() + back.x, player.getY() + 1.0, player.getZ() + back.z), 3);
        if (floor == null) {
            return false;
        }
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 60, 0, false, false));
        place(floor, Peeks.facing(Vec3d.ofBottomCenter(floor), player.getPos()), random.nextInt(STRIKE_STANCE));
        playSound(DreamSounds.LIK_MOVE, 1.2f, 1.3f);
        ambushIn = AMBUSH_TICKS;
        ambushRest = 100;
        peeking = false;
        return true;
    }

    /** Кто успел обернуться, того не тронет: только посмотрит в лицо. */
    private void ambush() {
        ambushIn--;
        if (attacker == null || !attacker.isAlive() || attacker.getWorld() != getWorld()) {
            ambushIn = 0;
            return;
        }
        if (ambushIn == SWING_TICKS) {
            Vec3d to = getPos().add(0.0, 1.8, 0.0).subtract(attacker.getEyePos()).normalize();
            if (attacker.getRotationVec(1.0f).dotProduct(to) > 0.5) {
                ambushIn = 0;
                playSound(DreamSounds.LIK_NOTICE, 1.2f, 0.9f);
                act("twitch");
                return;
            }
            setStance(STRIKE_STANCE);
            face(attacker);
            act("strike");
            playSound(DreamSounds.LIK_STRIKE, 1.6f, 1.0f);
        } else if (ambushIn == 0) {
            hit(attacker);
        }
    }

    private void hit(ServerPlayerEntity player) {
        if (squaredDistanceTo(player) > 4.5 * 4.5 || !canSee(player)
                || !player.damage(getDamageSources().mobAttack(this), 5.0f)) {
            return;
        }
        player.takeKnockback(0.8, getX() - player.getX(), getZ() - player.getZ());
        player.velocityModified = true;
        DreamState.drainClarity(player, 6.0f);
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
                state -> state.setAndContinue(isDead() ? DEATH : STANCES[getStance()])));
        AnimationController<LikEntity> actions =
                new AnimationController<>(this, "act", 2, state -> PlayState.STOP);
        for (String entry : ACTIONS) {
            String[] parts = entry.split(":");
            for (char stance : parts[1].toCharArray()) {
                actions.triggerableAnim(parts[0] + stance, RawAnimation.begin().thenPlay(parts[0] + stance));
            }
        }
        controllers.add(actions);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animationCache;
    }
}
