package yaboichips.rogue_planets.common.items.crystals;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yaboichips.rogue_planets.RoguePlanets;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** A ring that spreads out from where a crystal was used, catching each hostile mob once as it passes. */
final class CrystalRing {
    private static final double MAX_RADIUS = 10.0;
    private static final int STEPS = 30; // one a tick
    private static final int PARTICLES_PER_BLOCK = 10; // of radius

    private CrystalRing() {
    }

    static void spread(ServerLevel level, Player user, ParticleOptions particle, Consumer<LivingEntity> effect) {
        Vec3 center = user.position();
        AABB start = user.getBoundingBox();
        Set<UUID> caught = new HashSet<>();

        for (int step = 1; step <= STEPS; step++) {
            double radius = (MAX_RADIUS / STEPS) * step;
            RoguePlanets.scheduleTask(step, () -> {
                showRing(level, center, particle, radius);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, start.inflate(radius))) {
                    if (!(target instanceof Enemy) || !caught.add(target.getUUID())) continue;
                    effect.accept(target);
                    float damage = (float) Math.max(0, 20.0 - center.distanceTo(target.position()));
                    target.hurt(target.damageSources().magic(), damage);
                }
            });
        }
    }

    private static void showRing(ServerLevel level, Vec3 center, ParticleOptions particle, double radius) {
        int count = (int) Math.ceil(radius * PARTICLES_PER_BLOCK);
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            level.sendParticles(particle, center.x + radius * Math.cos(angle), center.y, center.z + radius * Math.sin(angle),
                    1, 0, 0, 0, 0);
        }
    }
}
