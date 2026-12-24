package yaboichips.rogue_planets.common.items.tools;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import yaboichips.rogue_planets.RoguePlanets;
import yaboichips.rogue_planets.common.items.augments.AugmentType;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The sword's right click augments: a dash, and a hilt smash on whatever is in front of a sneaking player.
 * Each keeps its own recharge, which the vanilla item cooldown couldn't, as that would block both at once.
 */
public final class SwordAbilities {
    public static final float SMASH_DAMAGE = 20;
    public static final int SMASH_COOLDOWN_TICKS = 600;
    public static final int DASH_COOLDOWN_TICKS = 40;

    // Tuned to carry a mob about 8 blocks over flat ground.
    private static final double SMASH_PUSH = 1.45;
    private static final double SMASH_LIFT = 0.5;
    private static final double DASH_SPEED = 1.5;
    private static final double DASH_LIFT = 0.25;

    // The tick from which each player's next use works.
    private static final Map<UUID, Long> SMASH_READY = new HashMap<>();
    private static final Map<UUID, Long> DASH_READY = new HashMap<>();

    private SwordAbilities() {
    }

    /**
     * Uses whichever ability this right click calls for. Runs on both sides, and returns whether the click was
     * taken; only the server does anything with it.
     */
    static boolean use(Player player, ItemStack sword) {
        if (player.isShiftKeyDown() && AugmentUtil.hasAugment(sword, AugmentType.HILT_SMASH)) {
            LivingEntity target = smashTarget(player);
            if (target == null) return false;
            if (player instanceof ServerPlayer serverPlayer) smash(serverPlayer, sword, target);
            return true;
        }
        if (AugmentUtil.hasAugment(sword, AugmentType.DASH)) {
            if (player instanceof ServerPlayer serverPlayer) dash(serverPlayer);
            return true;
        }
        return false;
    }

    /** The living thing under the crosshair and within arm's reach. */
    @Nullable
    private static LivingEntity smashTarget(Player player) {
        Vec3 eye = player.getEyePosition();
        double reach = player.getEntityReach() + 0.5;
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        BlockHitResult wall = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) end = wall.getLocation();

        AABB search = new AABB(eye, end).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, eye, end, search,
                entity -> entity instanceof LivingEntity && entity.isAlive() && !entity.isSpectator() && entity.isPickable(), 0.3F);
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    private static void smash(ServerPlayer player, ItemStack sword, LivingEntity target) {
        long wait = SMASH_READY.getOrDefault(player.getUUID(), 0L) - RoguePlanets.currentTick;
        if (wait > 0) {
            player.displayClientMessage(Component.literal("Hilt Smash recharges in " + (wait + 19) / 20 + "s"), true);
            return;
        }
        // It lands in full even on something that was only just hit.
        target.invulnerableTime = 0;
        // Workers, the Goober and anyone protected from the player shrug it off, and it isn't used up on them.
        if (!target.hurt(player.damageSources().playerAttack(player), SMASH_DAMAGE)) return;

        Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, player.getYRot()) : away.normalize();
        target.setDeltaMovement(away.x * SMASH_PUSH, SMASH_LIFT, away.z * SMASH_PUSH);
        target.hurtMarked = true; // so a player on the receiving end is told to move

        sword.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        player.swing(InteractionHand.MAIN_HAND, true);
        player.level().playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 0.6F);
        SMASH_READY.put(player.getUUID(), RoguePlanets.currentTick + SMASH_COOLDOWN_TICKS);
    }

    private static void dash(ServerPlayer player) {
        if (DASH_READY.getOrDefault(player.getUUID(), 0L) > RoguePlanets.currentTick) return;
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        player.setDeltaMovement(forward.x * DASH_SPEED, DASH_LIFT, forward.z * DASH_SPEED);
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        player.resetFallDistance();
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 1.4F);
        DASH_READY.put(player.getUUID(), RoguePlanets.currentTick + DASH_COOLDOWN_TICKS);
    }
}
