package yaboichips.rogue_planets.common.blocks;

import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.WeepingVinesPlantBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import yaboichips.rogue_planets.core.RPBlocks;

public class VoidVinesPlantBlock extends WeepingVinesPlantBlock {
    public VoidVinesPlantBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected GrowingPlantHeadBlock getHeadBlock() {
        return (GrowingPlantHeadBlock) RPBlocks.VOID_VINES.get();
    }
}
