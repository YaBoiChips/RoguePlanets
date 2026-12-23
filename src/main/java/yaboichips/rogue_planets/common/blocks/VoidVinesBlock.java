package yaboichips.rogue_planets.common.blocks;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeepingVinesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import yaboichips.rogue_planets.core.RPBlocks;

public class VoidVinesBlock extends WeepingVinesBlock {
    public VoidVinesBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected Block getBodyBlock() {
        return RPBlocks.VOID_VINES_PLANT.get();
    }
}
