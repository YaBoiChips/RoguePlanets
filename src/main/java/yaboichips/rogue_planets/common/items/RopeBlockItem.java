package yaboichips.rogue_planets.common.items;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import yaboichips.rogue_planets.RoguePlanets;


public class RopeBlockItem extends BlockItem {
    public RopeBlockItem(Block p_40565_, Properties p_40566_) {
        super(p_40565_, p_40566_);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.FAIL;
        }
        // Only the server places rope; the client just shows what it's sent.
        if (level instanceof ServerLevel serverLevel) {
            scheduleRopePlacement(serverLevel, context.getClickedPos().below(), player);
        }
        return InteractionResult.CONSUME;
    }

    private void scheduleRopePlacement(ServerLevel level, BlockPos startPos, Player player) {
        RoguePlanets.scheduleTask(10, () -> placeRope(level, startPos, player));
    }

    private void placeRope(ServerLevel level, BlockPos currentPos, Player player) {
        // Not placing the next one is what ends this rope: at the ground, or once its owner is gone.
        if (!player.isAlive() || player.level() != level || level.isOutsideBuildHeight(currentPos)
                || !level.isEmptyBlock(currentPos)) {
            return;
        }
        ItemStack ropeStack = findRopeInInventory(player);
        if (ropeStack == ItemStack.EMPTY) {
            return;
        }
        level.setBlock(currentPos, this.getBlock().defaultBlockState(), 3);
        level.playSound(null, currentPos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1, 1);
        level.sendParticles(ParticleTypes.POOF, currentPos.getX() + 0.5, currentPos.getY() + 0.5, currentPos.getZ() + 0.5, 1, 0, 0, 0, 0);
        if (!player.isCreative()) {
            ropeStack.shrink(1);
        }
        scheduleRopePlacement(level, currentPos.below(), player);
    }

    private ItemStack findRopeInInventory(Player player) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(this)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
