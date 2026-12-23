package yaboichips.rogue_planets.common.entities.workers.mechanic;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;
import yaboichips.rogue_planets.common.entities.goober.GooberData;
import yaboichips.rogue_planets.common.entities.workers.HumanMob;

import static yaboichips.rogue_planets.RoguePlanets.MODID;

public class Mechanic extends HumanMob {
    public Mechanic(EntityType<? extends Mob> type, Level level) {
        super(type, level);
    }

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (p instanceof ServerPlayer player) {
            if (!PlayerDataUtils.getIsInitiated(player)) {
                player.sendSystemMessage(Component.literal("I don't work on strangers' Goobers. Go see the CEO."));
            } else {
                GooberData data = PlayerDataUtils.getGooberData(player);
                if (data != null) {
                    player.openMenu(new SimpleMenuProvider((id, playerInv, container) -> new MechanicMenu(id, playerInv, data, this), Component.literal("Mechanic")));
                }
            }
        }
        // Marked as handled on both sides, or the click goes on to use whatever is in the player's hands.
        return InteractionResult.sidedSuccess(p.level().isClientSide);
    }

    @Override
    public ResourceLocation getTextureLocation() {
        // Borrowing the CEO's look until the Mechanic gets its own.
        return ResourceLocation.fromNamespaceAndPath(MODID, "textures/entity/mechanic.png");
    }
}
