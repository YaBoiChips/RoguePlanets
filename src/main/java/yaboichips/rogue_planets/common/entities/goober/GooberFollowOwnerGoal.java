package yaboichips.rogue_planets.common.entities.goober;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * The wolf's follow-and-teleport behaviour, with two differences: the Goober runs when it has
 * fallen behind, and it also teleports when it's stuck, not only when it's far away.
 */
public class GooberFollowOwnerGoal extends Goal {
    private static final double START_DISTANCE = 4.0D;
    private static final double STOP_DISTANCE = 2.5D;
    // Further out than a wolf's 12, so there is room to run (past 10) before it gives up and teleports.
    private static final double TELEPORT_DISTANCE = 20.0D;

    private static final double WALK_SPEED = 1.05D;
    private static final double RUN_SPEED = 1.35D;

    private static final int REPATH_TICKS = 10;
    // Moving less than a block in this long while trying to follow counts as stuck.
    private static final int STUCK_TICKS = 60;

    private final GooberEntity goober;
    private LivingEntity owner;
    private int repathTicks;
    private int stuckTicks;
    private Vec3 lastPosition = Vec3.ZERO;
    private float oldWaterCost;

    public GooberFollowOwnerGoal(GooberEntity goober) {
        this.goober = goober;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity candidate = goober.getOwner();
        if (candidate == null || candidate.isSpectator() || isHeldInPlace()) return false;
        if (goober.distanceToSqr(candidate) < START_DISTANCE * START_DISTANCE) return false;
        owner = candidate;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !isHeldInPlace()
                && owner.isAlive()
                && owner.level() == goober.level()
                && goober.distanceToSqr(owner) > STOP_DISTANCE * STOP_DISTANCE;
    }

    private boolean isHeldInPlace() {
        return goober.isLidBusy() || goober.isDropping() || goober.isPassenger() || goober.isLeashed();
    }

    @Override
    public void start() {
        repathTicks = 0;
        stuckTicks = 0;
        lastPosition = goober.position();
        oldWaterCost = goober.getPathfindingMalus(BlockPathTypes.WATER);
        goober.setPathfindingMalus(BlockPathTypes.WATER, 0.0F);
    }

    @Override
    public void stop() {
        owner = null;
        goober.getNavigation().stop();
        goober.setPathfindingMalus(BlockPathTypes.WATER, oldWaterCost);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        goober.getLookControl().setLookAt(owner, 10.0F, goober.getMaxHeadXRot());

        if (goober.distanceToSqr(owner) >= TELEPORT_DISTANCE * TELEPORT_DISTANCE) {
            teleportToOwner();
            return;
        }

        double speed = goober.isRunning() ? RUN_SPEED : WALK_SPEED;
        if (--repathTicks <= 0) {
            repathTicks = REPATH_TICKS;
            goober.getNavigation().moveTo(owner, speed);
        }
        goober.getNavigation().setSpeedModifier(speed);

        if (++stuckTicks >= STUCK_TICKS) {
            if (goober.position().distanceToSqr(lastPosition) < 1.0D) {
                teleportToOwner();
            }
            stuckTicks = 0;
            lastPosition = goober.position();
        }
    }

    private void teleportToOwner() {
        BlockPos ownerPos = owner.blockPosition();
        RandomSource random = goober.getRandom();
        for (int attempt = 0; attempt < 10; attempt++) {
            int dx = random.nextIntBetweenInclusive(-3, 3);
            int dy = random.nextIntBetweenInclusive(-1, 1);
            int dz = random.nextIntBetweenInclusive(-3, 3);
            if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
            if (tryTeleportTo(ownerPos.offset(dx, dy, dz))) return;
        }
        // Tunnels too tight for any of those spots are common while mining: go right to the owner.
        if (owner.onGround()) {
            tryTeleportTo(ownerPos);
        }
    }

    private boolean tryTeleportTo(BlockPos pos) {
        if (WalkNodeEvaluator.getBlockPathTypeStatic(goober.level(), pos.mutable()) != BlockPathTypes.WALKABLE) {
            return false;
        }
        if (!goober.level().noCollision(goober, goober.getBoundingBox().move(pos.subtract(goober.blockPosition())))) {
            return false;
        }
        goober.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, goober.getYRot(), goober.getXRot());
        goober.getNavigation().stop();
        goober.resetFall();
        repathTicks = 0;
        return true;
    }
}
