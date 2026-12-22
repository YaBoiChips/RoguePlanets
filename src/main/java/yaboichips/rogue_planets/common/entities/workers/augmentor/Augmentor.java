package yaboichips.rogue_planets.common.entities.workers.augmentor;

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
import yaboichips.rogue_planets.common.entities.workers.HumanMob;

import static yaboichips.rogue_planets.RoguePlanets.MODID;

public class Augmentor extends HumanMob {
    public Augmentor(EntityType<? extends Mob> p_21368_, Level p_21369_) {
        super(p_21368_, p_21369_);
    }
    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (p instanceof ServerPlayer player) {
            if (!PlayerDataUtils.getIsInitiated(player)) {
                player.sendSystemMessage(Component.literal("Who are you? I only talk to qualified personal!"));
            } else {
                player.openMenu(new SimpleMenuProvider((id, playerInv, container) -> new AugmentorMenu(id, playerInv, PlayerDataUtils.getPlanetContainer(player), PlayerDataUtils.getArmorContainer(player)), Component.literal("Augmentor")));
            }
        }
        // Marked as handled on both sides, or the click goes on to use whatever is in the player's hands.
        return InteractionResult.sidedSuccess(p.level().isClientSide);
    }

    @Override
    public ResourceLocation getTextureLocation() {
        return ResourceLocation.fromNamespaceAndPath(MODID, "textures/entity/old_man.png");
    }
}