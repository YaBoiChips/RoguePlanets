package yaboichips.rogue_planets.common.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/** Where the canon stands on a planet, saved with the planet, so whoever follows later can be pointed at it. */
public class CanonSite extends SavedData {
    private static final String DATA_NAME = "rogueplanets_canon_site";

    private final BlockPos pos;

    private CanonSite(BlockPos pos) {
        this.pos = pos;
    }

    public static void set(ServerLevel planet, BlockPos pos) {
        CanonSite site = new CanonSite(pos);
        site.setDirty();
        planet.getDataStorage().set(DATA_NAME, site);
    }

    @Nullable
    public static BlockPos get(ServerLevel planet) {
        CanonSite site = planet.getDataStorage().get(tag -> new CanonSite(BlockPos.of(tag.getLong("Pos"))), DATA_NAME);
        return site == null ? null : site.pos;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("Pos", pos.asLong());
        return tag;
    }
}
