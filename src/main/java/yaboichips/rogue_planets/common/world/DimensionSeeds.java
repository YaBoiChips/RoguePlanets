package yaboichips.rogue_planets.common.world;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-dimension terrain seed overrides for the planet dimensions Infiniverse creates at
 * runtime. The server's real world seed (what the overworld, nether, end and any datapack
 * dimension use) is never touched - a dimension only gets a different seed if it has an entry
 * here, which {@code ServerLevelMixin} consults from {@link net.minecraft.server.level.ServerLevel#getSeed()}.
 * Register a seed (via {@link #set}) before the dimension is actually constructed, since chunk
 * generation reads the seed the moment the level's ChunkMap is built.
 * <p>
 * The seeds are saved with the overworld, so a planet goes on generating the same terrain after a restart.
 */
public class DimensionSeeds {
    private static final String DATA_NAME = "rogueplanets_dimension_seeds";
    // Read from world generation threads, so lookups go here rather than to the saved data.
    private static final Map<ResourceKey<Level>, Long> SEEDS = new ConcurrentHashMap<>();
    private static Store store;

    private DimensionSeeds() {
    }

    /** Reads back a world's seeds. Has to happen before its planets are loaded. */
    public static void load(ServerLevel overworld) {
        SEEDS.clear();
        store = overworld.getDataStorage().computeIfAbsent(DimensionSeeds::read, Store::new, DATA_NAME);
    }

    private static Store read(CompoundTag tag) {
        for (String name : tag.getAllKeys()) {
            SEEDS.put(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(name)), tag.getLong(name));
        }
        return new Store();
    }

    public static void set(ResourceKey<Level> dimension, long seed) {
        SEEDS.put(dimension, seed);
        markDirty();
    }

    public static boolean has(ResourceKey<Level> dimension) {
        return SEEDS.containsKey(dimension);
    }

    public static long get(ResourceKey<Level> dimension, long fallback) {
        return SEEDS.getOrDefault(dimension, fallback);
    }

    public static void remove(ResourceKey<Level> dimension) {
        SEEDS.remove(dimension);
        markDirty();
    }

    private static void markDirty() {
        if (store != null) store.setDirty();
    }

    private static class Store extends SavedData {
        @Override
        public CompoundTag save(CompoundTag tag) {
            SEEDS.forEach((dimension, seed) -> tag.putLong(dimension.location().toString(), seed));
            return tag;
        }
    }
}
