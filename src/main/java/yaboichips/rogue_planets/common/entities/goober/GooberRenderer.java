package yaboichips.rogue_planets.common.entities.goober;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class GooberRenderer extends GeoEntityRenderer<GooberEntity> {

    public GooberRenderer(EntityRendererProvider.Context context) {
        super(context, new GooberModel());
        this.shadowRadius = 0.3F;
    }
}
