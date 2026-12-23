package yaboichips.rogue_planets.common.entities.goober;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;
import yaboichips.rogue_planets.common.entities.workers.merchant.MerchantBuy;
import yaboichips.rogue_planets.common.items.PlanetGear;
import yaboichips.rogue_planets.core.RPEntities;

/** When a player's Goober appears and disappears, and what happens to its cargo. */
public class GooberTrips {

    private GooberTrips() {
    }

    /** Call once the canon has put the player on a planet: their Goober drops in beside them. */
    public static void arrive(ServerPlayer player, int slowFallTicks) {
        GooberData data = PlayerDataUtils.getGooberData(player);
        if (data == null) return;
        ServerLevel level = player.serverLevel();
        GooberEntity goober = RPEntities.GOOBER.get().create(level);
        if (goober == null) return;

        goober.moveTo(player.getX() + GooberEntity.DROP_OFFSET_X, player.getY(), player.getZ(), player.getYRot(), 0.0F);
        goober.setOwnerUUID(player.getUUID());
        goober.setTame(true);
        goober.setCustomName(Component.literal(data.getDisplayName(player.getGameProfile().getName())));
        goober.setCustomNameVisible(true);
        goober.dropWithOwner(slowFallTicks);
        data.startTrip(goober.getUUID());
        level.addFreshEntity(goober);
    }

    /** Call when the player leaves a planet alive: the Goober goes away and its cargo is sold. */
    public static void leave(ServerPlayer player, ResourceKey<Level> planet) {
        GooberData data = PlayerDataUtils.getGooberData(player);
        if (data == null) return;
        ServerLevel level = player.server.getLevel(planet);
        if (level != null && data.getActiveGoober() != null) {
            Entity goober = level.getEntity(data.getActiveGoober());
            if (goober != null) {
                goober.discard();
            }
        }
        if (data.isOnTrip()) {
            sellCargo(player, data.getInventory());
        }
        data.endTrip();
    }

    // Anything else without a price stays in the bag.
    private static void sellCargo(ServerPlayer player, Container bag) {
        int sold = 0;
        int credits = 0;
        for (int i = 0; i < bag.getContainerSize(); i++) {
            ItemStack stack = bag.getItem(i);
            if (stack.isEmpty()) continue;
            // Gear in the bag is only the trip's copy; the original is still in storage.
            if (PlanetGear.isGear(stack)) {
                bag.setItem(i, ItemStack.EMPTY);
                continue;
            }
            int price = MerchantBuy.priceOf(stack.getItem());
            if (price < 0) continue;
            sold += stack.getCount();
            credits += price * stack.getCount();
            bag.setItem(i, ItemStack.EMPTY);
        }
        if (sold == 0) return;
        PlayerDataUtils.addCredits(player, credits);
        player.sendSystemMessage(Component.literal("Your Goober sold " + sold + " items for " + credits + "\u20a1"));
    }
}
