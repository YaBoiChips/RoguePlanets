package yaboichips.rogue_planets.common.entities.workers.ceo;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;
import yaboichips.rogue_planets.common.containers.PlanetArmorContainer;
import yaboichips.rogue_planets.common.containers.PlanetInventoryContainer;
import yaboichips.rogue_planets.common.items.LevelableItem;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;
import yaboichips.rogue_planets.core.RPItems;
import yaboichips.rogue_planets.core.RPMenus;

import java.util.ArrayList;
import java.util.List;

/** No slots: just whether the player has earned their lay off, and the button to take it. */
public class CEOMenu extends AbstractContainerMenu {
    public static final int LAY_OFF_BUTTON = 0;
    private static final int LAY_OFF_LEVEL = 20;

    // Null on the client, which only hears about eligibility through the data slot.
    @Nullable
    private final Container inventory;
    @Nullable
    private final Container armor;
    private final DataSlot eligible;

    public CEOMenu(int id, Inventory playerInventory, @Nullable Container inventory, @Nullable Container armor) {
        super(RPMenus.CEO_MENU.get(), id);
        this.inventory = inventory;
        this.armor = armor;
        this.eligible = addDataSlot(inventory == null ? DataSlot.standalone() : new DataSlot() {
            @Override
            public int get() {
                return maxedGear().isEmpty() ? 0 : 1;
            }

            @Override
            public void set(int value) {
            }
        });
    }

    public CEOMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, (Container) null, null);
    }

    public boolean canLayOff() {
        return eligible.get() != 0;
    }

    // The pieces that have been levelled far enough to count towards a lay off.
    private List<AugmentTarget> maxedGear() {
        List<AugmentTarget> maxed = new ArrayList<>();
        for (AugmentTarget target : AugmentTarget.values()) {
            ItemStack stack = AugmentUtil.getTargetItem(target, armor, inventory);
            if (stack.getItem() instanceof LevelableItem levelable && levelable.getLevel(stack) >= LAY_OFF_LEVEL) {
                maxed.add(target);
            }
        }
        return maxed;
    }

    @Override
    public boolean clickMenuButton(Player clicker, int id) {
        if (id != LAY_OFF_BUTTON || inventory == null || !(clicker instanceof ServerPlayer serverPlayer)) return false;
        layOff(serverPlayer);
        return true;
    }

    private void layOff(ServerPlayer serverPlayer) {
        List<AugmentTarget> maxed = maxedGear();
        if (maxed.isEmpty()) {
            serverPlayer.sendSystemMessage(Component.literal("You haven't worked long enough for the lay off, come back to me with a Level 20 Item"));
            return;
        }
        PlayerDataUtils.setInitiated(serverPlayer, false);
        maxed.forEach(target -> PlayerDataUtils.addGearReset(serverPlayer, target));

        // The gear is about to be replaced, so whatever is installed on it comes back.
        int recovered = recoverFromStorage(serverPlayer)
                + stripAugments(serverPlayer.getInventory().items)
                + stripAugments(serverPlayer.getInventory().armor)
                + stripAugments(serverPlayer.getInventory().offhand);
        giveAugments(serverPlayer, recovered + 1);

        String severance = recovered > 0 ? ", and your " + recovered + " back as severance." : ".";
        serverPlayer.sendSystemMessage(Component.literal("If you worked longer we would have had to pay you benefits. Here's an Augment for your trouble" + severance));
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

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
