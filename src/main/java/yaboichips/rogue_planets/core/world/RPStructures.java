package yaboichips.rogue_planets.core.world;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import yaboichips.rogue_planets.common.world.NearSpawnPlacement;

import static yaboichips.rogue_planets.RoguePlanets.MODID;

public class RPStructures {
    public static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, MODID);

    public static final RegistryObject<StructurePlacementType<NearSpawnPlacement>> NEAR_SPAWN =
            PLACEMENTS.register("near_spawn", () -> () -> NearSpawnPlacement.CODEC);
}
