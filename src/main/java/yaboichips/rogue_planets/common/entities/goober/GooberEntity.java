package yaboichips.rogue_planets.common.entities.goober;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;

import java.util.UUID;

/**
 * A player's pack buddy on a planet: follows its owner like a wolf, carries items, and fights once
 * the Mechanic has taught it to. See {@link GooberTrips} for when it spawns and {@link GooberData}
 * for what it remembers between trips.
 */
public class GooberEntity extends TamableAnimal implements GeoEntity {

    /** The bag on its back. The Goober stands still unless this is SHUT. */
    public enum Lid {SHUT, OPEN, CLOSING}

    private static final EntityDataAccessor<Integer> DATA_LID = SynchedEntityData.defineId(GooberEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_RUNNING = SynchedEntityData.defineId(GooberEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FALLING = SynchedEntityData.defineId(GooberEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int BLEND_TICKS = 2;
    // The "close" animation is 1.32s long (26.4 ticks) and starts after the blend into it.
    private static final int CLOSING_TICKS = 27 + BLEND_TICKS;

    private static final double RUN_DISTANCE = 10.0D;
    // A block of slack so it doesn't flicker between walking and running right on the boundary.
    private static final double WALK_DISTANCE = 9.0D;

    // Dropping further than this counts as falling: it gets the "fall" animation and slow falling.
    private static final double FALL_TRIGGER_DISTANCE = 4.0D;
    // Fastest it is still going just after slow falling kicks in, in blocks per tick.
    private static final double BRAKED_FALL_SPEED = 0.2D;
    private static final int SLOW_FALL_REFRESH_TICKS = 20;

    // How far beside its owner it arrives. Close enough to stay on the canon's landing platform.
    static final double DROP_OFFSET_X = 1.0D;

    private static final RawAnimation IDLE_ANIMATION = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIMATION = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation RUN_ANIMATION = RawAnimation.begin().thenLoop("run");
    private static final RawAnimation OPEN_ANIMATION = RawAnimation.begin().thenPlayAndHold("open");
    private static final RawAnimation CLOSE_ANIMATION = RawAnimation.begin().thenPlayAndHold("close");
    private static final RawAnimation FALL_ANIMATION = RawAnimation.begin().thenLoop("fall");

    private final AnimatableInstanceCache animatableInstanceCache = GeckoLibUtil.createInstanceCache(this);

    private int closingTicks;
    // Kept here rather than in the attack goal, which forgets its cooldown every time it restarts.
    private int nextBiteTick;
    private boolean dropping;
    // Highest point since it last had footing.
    private double fallPeakY = -Double.MAX_VALUE;

    public GooberEntity(EntityType<? extends TamableAnimal> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.ATTACK_DAMAGE, GooberData.attackDamage(1))
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_LID, Lid.SHUT.ordinal());
        this.entityData.define(DATA_RUNNING, false);
        this.entityData.define(DATA_FALLING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.4F) {
            @Override
            public boolean canUse() {
                return canFight() && super.canUse();
            }
        });
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.3D, true) {
            @Override
            public boolean canUse() {
                return canFight() && super.canUse();
            }

            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distanceSquared) {
                if (distanceSquared <= getAttackReachSqr(target)) {
                    bite(target);
                }
            }
        });
        this.goalSelector.addGoal(4, new GooberFollowOwnerGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return canFight() && super.canUse();
            }
        });
        this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this) {
            @Override
            public boolean canUse() {
                return canFight() && super.canUse();
            }
        });
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return canFight() && super.canUse();
            }
        });
    }

    private boolean canFight() {
        return !dropping && combatLevel() > 0;
    }

    // Read from the owner each time, so an upgrade counts straight away.
    private int combatLevel() {
        if (!(getOwner() instanceof ServerPlayer owner)) return 0;
        GooberData data = PlayerDataUtils.getGooberData(owner);
        return data == null ? 0 : data.getLevel(GooberUpgrade.COMBAT);
    }

    // Hits as hard and as often as the combat level allows.
    private void bite(LivingEntity target) {
        int level = combatLevel();
        if (level <= 0 || tickCount < nextBiteTick) return;
        nextBiteTick = tickCount + GooberData.attackTicks(level);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(GooberData.attackDamage(level));
        swing(InteractionHand.MAIN_HAND);
        doHurtTarget(target);
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (target instanceof Creeper || target instanceof Ghast || target instanceof ArmorStand) return false;
        return !(target instanceof TamableAnimal pet && pet.isTame());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof Player) && super.canAttack(target);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isOwnedBy(player)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            openInventory(serverPlayer);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void openInventory(ServerPlayer player) {
        GooberData data = PlayerDataUtils.getGooberData(player);
        if (data == null) return;
        int slots = data.getSlotCount();
        NetworkHooks.openScreen(player, new SimpleMenuProvider(
                (id, playerInventory, p) -> new GooberMenu(id, playerInventory, data.getInventory(), slots, this),
                getDisplayName()), buf -> buf.writeVarInt(slots));
        if (player.containerMenu instanceof GooberMenu) {
            setLid(Lid.OPEN);
            getNavigation().stop();
        }
    }

    /** Called when the owner closes the GUI: plays "close" through before the Goober moves again. */
    public void closeLid() {
        if (getLid() != Lid.OPEN) return;
        setLid(Lid.CLOSING);
        closingTicks = CLOSING_TICKS;
    }

    public Lid getLid() {
        return Lid.values()[this.entityData.get(DATA_LID)];
    }

    private void setLid(Lid lid) {
        this.entityData.set(DATA_LID, lid.ordinal());
    }

    public boolean isLidBusy() {
        return getLid() != Lid.SHUT;
    }

    public boolean isDropping() {
        return dropping;
    }

    public boolean isRunning() {
        return this.entityData.get(DATA_RUNNING);
    }

    public boolean isFalling() {
        return this.entityData.get(DATA_FALLING);
    }

    /** Forgets any fall in progress, for when it has been moved rather than dropped. */
    public void resetFall() {
        fallPeakY = getY();
        this.entityData.set(DATA_FALLING, false);
    }

    /** Slow-falls the Goober from the sky next to its owner when they arrive on a planet. */
    public void dropWithOwner(int slowFallTicks) {
        dropping = true;
        addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slowFallTicks));
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isLidBusy();
    }

    @Override
    public boolean isPushable() {
        return !isLidBusy() && super.isPushable();
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (!isLidBusy()) {
            super.knockback(strength, x, z);
        }
    }

    @Override
    public void aiStep() {
        if (isLidBusy()) {
            setDeltaMovement(0.0D, getDeltaMovement().y, 0.0D);
        }
        super.aiStep();
        if (!level().isClientSide && dropping) {
            fallBesideOwner();
        }
    }

    // Keeps the Goober alongside an owner who steers while slow falling.
    private void fallBesideOwner() {
        LivingEntity owner = getOwner();
        if (owner == null || onGround() || isInWater()) {
            dropping = false;
            return;
        }
        if (isLidBusy()) return;

        double above = getY() - owner.getY();
        if (above < -4.0D && owner.onGround()) {
            // The owner landed on something higher: let the follow goal take it from here.
            dropping = false;
            return;
        }

        double vx = Mth.clamp((owner.getX() + DROP_OFFSET_X - getX()) * 0.2D, -0.5D, 0.5D);
        double vz = Mth.clamp((owner.getZ() - getZ()) * 0.2D, -0.5D, 0.5D);
        double vy = getDeltaMovement().y;
        if (above > 1.0D) {
            // The further behind, the faster: the owner may be dropping well past slow-fall speed.
            vy = Math.min(vy, -Math.min(above * 0.25D, 2.0D));
        } else if (above < -1.0D) {
            vy = Math.max(vy, -0.1D);
        }
        setDeltaMovement(new Vec3(vx, vy, vz));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        if (closingTicks > 0 && --closingTicks == 0 && getLid() == Lid.CLOSING) {
            setLid(Lid.SHUT);
        }
        updateRunning();
        updateFalling();
        if (isLeftBehind()) {
            discard();
        }
    }

    private void updateRunning() {
        LivingEntity owner = getOwner();
        if (owner == null) {
            this.entityData.set(DATA_RUNNING, false);
            return;
        }
        double distance = distanceTo(owner);
        if (distance > RUN_DISTANCE) {
            this.entityData.set(DATA_RUNNING, true);
        } else if (distance < WALK_DISTANCE) {
            this.entityData.set(DATA_RUNNING, false);
        }
    }

    // Measured from the highest point rather than with fallDistance, which slow falling keeps at zero.
    private void updateFalling() {
        if (onGround() || isInWater() || isInLava() || onClimbable() || isPassenger()) {
            resetFall();
            return;
        }
        fallPeakY = Math.max(fallPeakY, getY());
        if (!isFalling()) {
            if (fallPeakY - getY() <= FALL_TRIGGER_DISTANCE) return;
            this.entityData.set(DATA_FALLING, true);
            // Slow falling only wears speed down gradually, so take off what has already built up.
            Vec3 motion = getDeltaMovement();
            setDeltaMovement(motion.x, Math.max(motion.y, -BRAKED_FALL_SPEED), motion.z);
        }
        MobEffectInstance slowFall = getEffect(MobEffects.SLOW_FALLING);
        if (slowFall == null || slowFall.getDuration() <= 5) {
            addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, SLOW_FALL_REFRESH_TICKS, 0, false, false));
        }
    }

    // True once the owner is off this planet, or has since been given a different Goober.
    private boolean isLeftBehind() {
        UUID ownerId = getOwnerUUID();
        if (ownerId == null || !(level() instanceof ServerLevel serverLevel)) return false;
        ServerPlayer owner = serverLevel.getServer().getPlayerList().getPlayer(ownerId);
        if (owner == null || !owner.isAlive()) return false;
        GooberData data = PlayerDataUtils.getGooberData(owner);
        if (data == null) return false;
        return owner.level() != level() || !getUUID().equals(data.getActiveGoober());
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // Nothing hurts it. /kill and the void still remove one, as they do the workers.
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    @Nullable
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", BLEND_TICKS, this::animate));
    }

    private PlayState animate(AnimationState<GooberEntity> state) {
        Lid lid = getLid();
        if (lid == Lid.OPEN) return state.setAndContinue(OPEN_ANIMATION);
        if (lid == Lid.CLOSING) return state.setAndContinue(CLOSE_ANIMATION);
        if (isFalling()) return state.setAndContinue(FALL_ANIMATION);
        if (this.walkAnimation.speed() > 0.08F && (onGround() || isInWater())) {
            return state.setAndContinue(isRunning() ? RUN_ANIMATION : WALK_ANIMATION);
        }
        return state.setAndContinue(IDLE_ANIMATION);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animatableInstanceCache;
    }
}
