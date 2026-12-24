package yaboichips.rogue_planets.common.world.carver;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeepingVinesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import yaboichips.rogue_planets.core.RPBlocks;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import static yaboichips.rogue_planets.RoguePlanets.MODID;

/**
 * Carves the small caverns, the deep caverns under them and the ways between. See {@link CavernLayout}.
 * <p>
 * A vanilla carver digs outwards from the chunks around the one being generated. This one instead works out
 * everything that falls inside a chunk at once, when the game asks about the chunk's own position.
 */
public class VoidCavernCarver extends WorldCarver<VoidCavernConfiguration> {
    private static final ResourceLocation SEED_NAME = new ResourceLocation(MODID, "void_cavern");
    private static final int MAX_CACHED_LAYOUTS = 16;

    private record Key(long seed, CavernLayout.Settings deep, CavernLayout.Settings small, float deepEntranceChance) {
    }

    // One per seed, as each planet has its own. Used from world generation threads.
    private final Map<Key, CavernLayout> layouts = new ConcurrentHashMap<>();

    public VoidCavernCarver(Codec<VoidCavernConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean isStartChunk(VoidCavernConfiguration config, RandomSource random) {
        return random.nextFloat() <= config.probability;
    }

    @Override
    public boolean carve(CarvingContext context, VoidCavernConfiguration config, ChunkAccess chunk,
                         Function<BlockPos, Holder<Biome>> biomes, RandomSource random, Aquifer aquifer,
                         ChunkPos startChunk, CarvingMask mask) {
        ChunkPos chunkPos = chunk.getPos();
        if (!startChunk.equals(chunkPos)) return false;

        CavernLayout layout = layout(context, config);
        byte[] grid = layout.build(chunkPos.getMinBlockX(), chunkPos.getMinBlockZ());

        int top = Math.min(layout.topY(), chunk.getMaxBuildHeight() - 1);
        int bottom = Math.max(layout.bottomY(), chunk.getMinBuildHeight());
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean carved = false;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = bottom; y <= top; y++) {
                    byte code = grid[layout.index(x, y, z)];
                    // Pillars, sideways pillars and aquifer bowls are just rock that is left where it is.
                    if (code != CavernLayout.AIR && code != CavernLayout.WATER && code != CavernLayout.VINE
                            && code != CavernLayout.VINE_TIP) continue;

                    pos.set(chunkPos.getMinBlockX() + x, y, chunkPos.getMinBlockZ() + z);
                    BlockState current = chunk.getBlockState(pos);
                    boolean rock = current.is(config.replaceable);
                    if (!rock && !current.isAir()) continue;
                    // Nothing to do above ground, where there is air already.
                    if (code == CavernLayout.AIR && !rock) continue;

                    chunk.setBlockState(pos, stateFor(code, random), false);
                    mask.set(x, y, z);
                    carved = true;
                }
            }
        }
        return carved;
    }

    private static BlockState stateFor(byte code, RandomSource random) {
        return switch (code) {
            case CavernLayout.WATER -> Blocks.WATER.defaultBlockState();
            case CavernLayout.VINE -> RPBlocks.VOID_VINES_PLANT.get().defaultBlockState();
            // The same spread of ages as naturally generated weeping vines, so some can still grow.
            case CavernLayout.VINE_TIP -> RPBlocks.VOID_VINES.get().defaultBlockState()
                    .setValue(WeepingVinesBlock.AGE, 17 + random.nextInt(9));
            default -> Blocks.CAVE_AIR.defaultBlockState();
        };
    }

    private CavernLayout layout(CarvingContext context, VoidCavernConfiguration config) {
        long seed = context.randomState().getOrCreateRandomFactory(SEED_NAME).at(0, 0, 0).nextLong();
        if (layouts.size() >= MAX_CACHED_LAYOUTS) layouts.clear();
        return layouts.computeIfAbsent(new Key(seed, config.cavern, config.smallCavern, config.deepEntranceChance),
                key -> new CavernLayout(key.seed(), key.deep(), key.small(), key.deepEntranceChance()));
    }
}
