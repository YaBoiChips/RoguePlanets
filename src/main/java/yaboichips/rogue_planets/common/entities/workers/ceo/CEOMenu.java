package yaboichips.rogue_planets.common.entities.workers.ceo;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;
import yaboichips.rogue_planets.common.containers.PlanetArmorContainer;
import yaboichips.rogue_planets.common.containers.PlanetInventoryContainer;
import yaboichips.rogue_planets.common.entities.workers.GearMenu;
import yaboichips.rogue_planets.common.items.LevelableItem;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;
import yaboichips.rogue_planets.core.RPItems;
import yaboichips.rogue_planets.core.RPMenus;

import java.util.List;

/**
 * Where a player picks which piece of gear to prestige, and is laid off for it. The gear slots are never
 * shown; they are there so the client can read each piece's level.
 */
public class CEOMenu extends GearMenu {
    public static final int LAY_OFF_LEVEL = 20;

    // How many times each piece has been prestiged, in AugmentTarget order.
    private final DataSlot[] prestiges = new DataSlot[AugmentTarget.values().length];

    public CEOMenu(int id, Inventory playerInventory, Container inventory, Container armor) {
        this(id, playerInventory, gearIn(inventory, armor), true);
    }

    private CEOMenu(int id, Inventory playerInventory, Container gear, boolean server) {
        super(RPMenus.CEO_MENU.get(), id, playerInventory);
        for (AugmentTarget target : AugmentTarget.values()) {
            addGearSlot(gear, target, 0, 0, () -> false);
        }
        for (AugmentTarget target : AugmentTarget.values()) {
            prestiges[target.ordinal()] = addDataSlot(!server ? DataSlot.standalone() : new DataSlot() {
                @Override
                public int get() {
                    return PlayerDataUtils.getGearResets((ServerPlayer) player, target);
                }

                @Override
                public void set(int value) {
                }
            });
        }
    }

    public CEOMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, emptyGear(), false);
    }

    /** The level of the piece in storage, or 0 if there isn't one. */
    public int getGearLevel(AugmentTarget target) {
        ItemStack stack = getGear(target);
        return stack.getItem() instanceof LevelableItem levelable ? levelable.getLevel(stack) : 0;
    }

    /** Whether a piece has been levelled far enough to be prestiged. */
    public boolean canPrestige(AugmentTarget target) {
        return getGearLevel(target) >= LAY_OFF_LEVEL;
    }

    public int getPrestiges(AugmentTarget target) {
        return prestiges[target.ordinal()].get();
    }

    /** Prestiges the piece whose ordinal is {@code id} and lays the player off. Runs on the server. */
    @Override
    public boolean clickMenuButton(Player clicker, int id) {
        if (!(clicker instanceof ServerPlayer serverPlayer) || id < 0 || id >= AugmentTarget.values().length) return false;
        // The old gear stays in storage until they are rehired, so this stops a second lay off for it.
        if (!PlayerDataUtils.getIsInitiated(serverPlayer)) return false;

        AugmentTarget target = AugmentTarget.values()[id];
        if (!canPrestige(target)) {
            serverPlayer.sendSystemMessage(Component.literal("You haven't worked long enough for the lay off, come back to me with a Level " + LAY_OFF_LEVEL + " Item"));
            return false;
        }
        layOff(serverPlayer, target);
        return true;
    }

    private void layOff(ServerPlayer serverPlayer, AugmentTarget target) {
        PlayerDataUtils.setInitiated(serverPlayer, false);
        PlayerDataUtils.addGearReset(serverPlayer, target);

        // The gear is about to be replaced, so whatever is installed on it comes back.
        int recovered = recoverFromStorage(serverPlayer)
                + stripAugments(serverPlayer.getInventory().items)
                + stripAugments(serverPlayer.getInventory().armor)
                + stripAugments(serverPlayer.getInventory().offhand);
        giveAugments(serverPlayer, recovered + 1);

        String severance = recovered > 0 ? ", and your " + recovered + " back as severance." : ".";
        serverPlayer.sendSystemMessage(Component.literal("If you worked longer we would have had to pay you benefits. Here's an Augment for your trouble" + severance));
        int count = PlayerDataUtils.getGearResets(serverPlayer, target);
        serverPlayer.sendSystemMessage(Component.literal("Your " + target.getLabel() + " has been prestiged " + count + (count == 1 ? " time." : " times.")));
    }

    /** Strips every augment off the gear in storage and says how many there were. */
    private static int recoverFromStorage(ServerPlayer player) {
        int recovered = 0;

        PlanetArmorContainer planetArmor = PlayerDataUtils.getArmorContainer(player);
        if (planetArmor != null) recovered += stripAugments(planetArmor.getItems());

        PlanetInventoryContainer planetInventory = PlayerDataUtils.getPlanetContainer(player);
        if (planetInventory != null) recovered += stripAugments(planetInventory.getItems());

        return recovered;
    }

    private static int stripAugments(List<ItemStack> items) {
        return items.stream().mapToInt(AugmentUtil::clearAugments).sum();
    }

    private static void giveAugments(ServerPlayer player, int count) {
        ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(RPItems.AUGMENT.get(), count));
    }
}
