package yaboichips.rogue_planets.core.world;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import yaboichips.rogue_planets.common.world.carver.VoidCavernCarver;
import yaboichips.rogue_planets.common.world.carver.VoidCavernConfiguration;
import yaboichips.rogue_planets.common.world.carver.old_VoidCavernCarver;
import yaboichips.rogue_planets.common.world.carver.old_VoidCavernConfiguration;

import static yaboichips.rogue_planets.RoguePlanets.MODID;

public class RPCarvers {
    public static final DeferredRegister<WorldCarver<?>> CARVERS = DeferredRegister.create(Registries.CARVER, MODID);

    public static final RegistryObject<WorldCarver<VoidCavernConfiguration>> VOID_CAVERN =
            CARVERS.register("void_cavern", () -> new VoidCavernCarver(VoidCavernConfiguration.CODEC));

    /** The previous caverns. Name it in a biome's carvers in place of void_cavern to go back to them. */
    public static final RegistryObject<WorldCarver<old_VoidCavernConfiguration>> OLD_VOID_CAVERN =
            CARVERS.register("old_void_cavern", () -> new old_VoidCavernCarver(old_VoidCavernConfiguration.CODEC));
}
