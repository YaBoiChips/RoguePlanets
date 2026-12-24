package yaboichips.rogue_planets.mixin;

import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yaboichips.rogue_planets.common.world.DimensionSeeds;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {

    // Hooks into Minecraft list both names, the one used here and the one the installed game uses, so
    // they need no name mappings to compile. IntelliJ's own compiler doesn't have any.
    @Inject(method = {"getSeed", "m_7328_"}, at = @At("RETURN"), cancellable = true, remap = false)
    private void rogueplanets$useDimensionSeed(CallbackInfoReturnable<Long> cir) {
        ServerLevel self = (ServerLevel) (Object) this;
        if (DimensionSeeds.has(self.dimension())) {
            cir.setReturnValue(DimensionSeeds.get(self.dimension(), cir.getReturnValue()));
        }
    }
}
