package yaboichips.rogue_planets.common.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import yaboichips.rogue_planets.core.world.RPStructures;
import yaboichips.rogue_planets.mixin.ChunkGeneratorStructureStateAccessor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Puts a structure in exactly one chunk of a world, near where players spawn.
 * <p>
 * The real spawn point isn't settled until chunks around it have been generated, which is too late
 * to add a structure to them. This works from the spot the game starts its spawn search at instead,
 * which the seed alone decides and which the spawn point ends up at or close to.
 * <p>
 * It only extends the random spread placement so that {@code /locate} still finds the structure.
 */
public class NearSpawnPlacement extends RandomSpreadStructurePlacement {

    public static final Codec<NearSpawnPlacement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 2048).fieldOf("max_distance").forGetter(placement -> placement.maxDistance),
            Codec.INT.fieldOf("salt").forGetter(NearSpawnPlacement::salt)
    ).apply(instance, NearSpawnPlacement::new));

    // Far enough out to reach the ends of the workshop, which can face any way from its chunk.
    private static final int FOOTPRINT = 32;

    private record Target(long seed, ChunkPos chunk) {
    }

    private final int maxDistance;
    // Worked out once a world. Read from world generation threads.
    private volatile Target target;

    public NearSpawnPlacement(int maxDistance, int salt) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, salt, Optional.empty(), 4096, 0, RandomSpreadType.LINEAR);
        this.maxDistance = maxDistance;
    }

    /** Works the chunks out as a world loads, ahead of any {@code /locate}, which only passes in the seed. */
    public static void prepare(ServerLevel level) {
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();
        for (Holder<StructureSet> set : state.possibleStructureSets()) {
            if (set.value().placement() instanceof NearSpawnPlacement placement) {
                placement.target(state);
            }
        }
    }

    private ChunkPos target(ChunkGeneratorStructureState state) {
        Target known = target;
        if (known == null || known.seed() != state.getLevelSeed()) {
            known = new Target(state.getLevelSeed(), choose(state));
            target = known;
        }
        return known.chunk();
    }

    // A random chunk in range, out of those with the best ground around them.
    private ChunkPos choose(ChunkGeneratorStructureState state) {
        Climate.Sampler sampler = state.randomState().sampler();
        BiomeSource biomes = ((ChunkGeneratorStructureStateAccessor) state).rogueplanets$getBiomeSource();
        ChunkPos spawn = new ChunkPos(sampler.findSpawnPosition());

        int reach = maxDistance / 16;
        List<ChunkPos> candidates = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (x * x + z * z <= reach * reach) {
                    candidates.add(new ChunkPos(spawn.x + x, spawn.z + z));
                }
            }
        }
        Collections.shuffle(candidates, new Random(state.getLevelSeed() + salt()));

        ChunkPos best = spawn;
        int bestScore = -1;
        for (ChunkPos candidate : candidates) {
            int score = score(biomes, sampler, candidate.getWorldPosition());
            if (score > bestScore) {
                best = candidate;
                bestScore = score;
            }
        }
        return best;
    }

    // Higher for flat, dry land: plains and meadows first, then anything that isn't water or steep.
    private static int score(BiomeSource biomes, Climate.Sampler sampler, BlockPos corner) {
        int score = 0;
        for (int x = -FOOTPRINT; x <= FOOTPRINT; x += FOOTPRINT) {
            for (int z = -FOOTPRINT; z <= FOOTPRINT; z += FOOTPRINT) {
                Holder<Biome> biome = biomes.getNoiseBiome(QuartPos.fromBlock(corner.getX() + x), QuartPos.fromBlock(64),
                        QuartPos.fromBlock(corner.getZ() + z), sampler);
                if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER)) continue;
                if (biome.is(BiomeTags.HAS_VILLAGE_PLAINS)) {
                    score += 4;
                } else if (biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL) || biome.is(BiomeTags.IS_JUNGLE)) {
                    score += 2;
                } else {
                    score += 3;
                }
            }
        }
        return score;
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        ChunkPos chunk = target(state);
        return chunk.x == x && chunk.z == z;
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int regionX, int regionZ) {
        Target known = target;
        return known != null && known.seed() == seed ? known.chunk() : ChunkPos.ZERO;
    }

    @Override
    public StructurePlacementType<?> type() {
        return RPStructures.NEAR_SPAWN.get();
    }
}
