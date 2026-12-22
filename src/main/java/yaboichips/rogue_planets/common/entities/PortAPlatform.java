package yaboichips.rogue_planets.common.entities;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import yaboichips.rogue_planets.core.RPEntities;
import yaboichips.rogue_planets.core.RPItems;

public class PortAPlatform extends ThrowableItemProjectile {
    int alive;

    public PortAPlatform(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    public PortAPlatform(Level p_37399_, LivingEntity p_37400_) {
        super(RPEntities.PORTAPLATFORM.get(), p_37400_, p_37399_);
    }

    @Override
    protected Item getDefaultItem() {
        return RPItems.PORTAPLATFORM.get();
    }

    @Override
    public void tick() {
        super.tick();
        // Bursts by itself if it hasn't hit anything.
        if (!this.level().isClientSide && this.isAlive() && ++alive > 50) {
            createPlatform(this.blockPosition());
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            createPlatform(BlockPos.containing(result.getLocation()));
        }
    }

    // Only fills air, fluids, grass and the like, so chests, bedrock and builds are left alone.
    private void createPlatform(BlockPos center) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos pos = center.offset(dx, 0, dz);
                if (this.level().getBlockState(pos).canBeReplaced()) {
                    this.level().setBlock(pos, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        this.discard();
    }
}
