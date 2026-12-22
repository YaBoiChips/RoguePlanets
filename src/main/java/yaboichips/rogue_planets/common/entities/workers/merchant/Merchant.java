package yaboichips.rogue_planets.common.entities.workers.merchant;

import net.minecraft.network.FriendlyByteBuf;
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
import net.minecraftforge.network.NetworkHooks;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;
import yaboichips.rogue_planets.common.entities.workers.HumanMob;

import java.util.Set;

import static yaboichips.rogue_planets.RoguePlanets.MODID;

public class Merchant extends HumanMob {
    public Merchant(EntityType<? extends Mob> mob, Level level) {
        super(mob, level);
    }


    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (p instanceof ServerPlayer player) {
            if (!PlayerDataUtils.getIsInitiated(player)) {
                player.sendSystemMessage(Component.literal("Who are you? I only sell to qualified personal!"));
            } else {
                Set<String> favorites = PlayerDataUtils.getMerchantFavorites(player);
                NetworkHooks.openScreen(player, new SimpleMenuProvider((id, playerInv, container) -> new MerchantMenu(id, playerInv, PlayerDataUtils.getPlanetContainer(player), favorites), Component.literal("Merchant")),
                        buf -> buf.writeCollection(favorites, FriendlyByteBuf::writeUtf));
            }
        }
        // Marked as handled on both sides, or the click goes on to use whatever is in the player's hands.
        return InteractionResult.sidedSuccess(p.level().isClientSide);
    }

    @Override
    public ResourceLocation getTextureLocation() {
        return ResourceLocation.fromNamespaceAndPath(MODID, "textures/entity/merchant.png");
    }
}