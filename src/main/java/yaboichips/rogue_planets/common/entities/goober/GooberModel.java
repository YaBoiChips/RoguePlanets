package yaboichips.rogue_planets.common.entities.goober;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

import static yaboichips.rogue_planets.RoguePlanets.MODID;

public class GooberModel extends GeoModel<GooberEntity> {
    @Override
    public ResourceLocation getModelResource(GooberEntity goober) {
        return ResourceLocation.fromNamespaceAndPath(MODID, "geo/goober.geo.json");
    }

    @Override
    public ResourceLocation getTextureResource(GooberEntity goober) {
        return ResourceLocation.fromNamespaceAndPath(MODID, "textures/entity/goober.png");
    }

    @Override
    public ResourceLocation getAnimationResource(GooberEntity goober) {
        return ResourceLocation.fromNamespaceAndPath(MODID, "animations/goober.animation.json");
    }
}
