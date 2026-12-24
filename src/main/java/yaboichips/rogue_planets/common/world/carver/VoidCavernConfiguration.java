package yaboichips.rogue_planets.common.world.carver;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.carver.CarverConfiguration;

/**
 * The usual carver settings, plus the blocks that size the two layers of {@link CavernLayout}: "cavern" for the
 * deep caverns and "small_cavern" for those above them.
 */
public class VoidCavernConfiguration extends CarverConfiguration {
    private static final Codec<CavernLayout.Range> RANGE = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 256).fieldOf("min").forGetter(CavernLayout.Range::min),
            Codec.intRange(0, 256).fieldOf("max").forGetter(CavernLayout.Range::max)
    ).apply(instance, CavernLayout.Range::new));

    // The limits on cell size and hall radius keep every hall within the neighbouring cells the layout looks at.
    private static final Codec<CavernLayout.Settings> SETTINGS = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("floor_y").forGetter(CavernLayout.Settings::floorY),
            Codec.INT.fieldOf("top_y").forGetter(CavernLayout.Settings::topY),
            Codec.intRange(64, 256).fieldOf("cell_size").forGetter(CavernLayout.Settings::cellSize),
            RANGE.fieldOf("hall_radius").forGetter(CavernLayout.Settings::hallRadius),
            RANGE.fieldOf("hall_height").forGetter(CavernLayout.Settings::hallHeight),
            RANGE.fieldOf("pillars_per_hall").forGetter(CavernLayout.Settings::pillars),
            RANGE.fieldOf("sideways_pillars_per_hall").forGetter(CavernLayout.Settings::beams),
            RANGE.fieldOf("aquifers_per_hall").forGetter(CavernLayout.Settings::aquifers),
            RANGE.fieldOf("cracks_per_hall").forGetter(CavernLayout.Settings::cracks),
            RANGE.fieldOf("cave_entrances_per_hall").forGetter(CavernLayout.Settings::entrances),
            Codec.floatRange(0, 1).fieldOf("vine_chance").forGetter(CavernLayout.Settings::vineChance),
            Codec.intRange(0, 8).fieldOf("floor_unevenness").forGetter(CavernLayout.Settings::floorUnevenness),
            Codec.INT.fieldOf("small_cave_bottom_y").forGetter(CavernLayout.Settings::smallCaveBottomY),
            RANGE.fieldOf("small_caves_per_hall").forGetter(CavernLayout.Settings::smallCaves),
            Codec.floatRange(0.25F, 1).optionalFieldOf("scale", 1F).forGetter(CavernLayout.Settings::scale)
    ).apply(instance, CavernLayout.Settings::new));

    public static final Codec<VoidCavernConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CarverConfiguration.CODEC.forGetter(config -> config),
            SETTINGS.fieldOf("cavern").forGetter(config -> config.cavern),
            SETTINGS.fieldOf("small_cavern").forGetter(config -> config.smallCavern),
            Codec.floatRange(0, 1).fieldOf("deep_entrance_chance").forGetter(config -> config.deepEntranceChance)
    ).apply(instance, VoidCavernConfiguration::new));

    public final CavernLayout.Settings cavern;
    public final CavernLayout.Settings smallCavern;
    // How likely each small cavern is to have a way down to the deep ones.
    public final float deepEntranceChance;

    public VoidCavernConfiguration(CarverConfiguration base, CavernLayout.Settings cavern,
                                   CavernLayout.Settings smallCavern, float deepEntranceChance) {
        super(base.probability, base.y, base.yScale, base.lavaLevel, base.debugSettings, base.replaceable);
        this.cavern = cavern;
        this.smallCavern = smallCavern;
        this.deepEntranceChance = deepEntranceChance;
    }
}
