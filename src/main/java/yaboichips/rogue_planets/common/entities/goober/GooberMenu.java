package yaboichips.rogue_planets.common.entities.goober;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import yaboichips.rogue_planets.common.entities.workers.merchant.MerchantBuy;
import yaboichips.rogue_planets.core.RPMenus;

public class GooberMenu extends AbstractContainerMenu {
    public static final int WIDTH = 196;
    public static final int COLUMNS = 10;
    public static final int SLOTS_Y = 18;
    public static final int PLAYER_INVENTORY_X = (WIDTH - 9 * 18) / 2 + 1;

    private final int gooberSlots;
    @Nullable
    private final GooberEntity goober;

    public GooberMenu(int id, Inventory playerInventory, Container container, int gooberSlots, @Nullable GooberEntity goober) {
        super(RPMenus.GOOBER_MENU.get(), id);
        this.gooberSlots = gooberSlots;
        this.goober = goober;

        for (int i = 0; i < gooberSlots; i++) {
            this.addSlot(new Slot(container, i, slotX(i, gooberSlots), slotY(i)) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return canCarry(stack);
                }
            });
        }
        int inventoryY = getPlayerInventoryY();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, PLAYER_INVENTORY_X + col * 18, inventoryY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, PLAYER_INVENTORY_X + col * 18, inventoryY + 58));
        }
    }

    public GooberMenu(int id, Inventory playerInventory, FriendlyByteBuf buf) {
        this(id, playerInventory, new SimpleContainer(GooberData.MAX_SLOTS), buf.readVarInt(), null);
    }

    /** The bag only takes what the company buys. Anything else already in it can still be taken out. */
    private static boolean canCarry(ItemStack stack) {
        return MerchantBuy.priceOf(stack.getItem()) >= 0;
    }

    // Each row is centred, so the first five slots and any half row sit in the middle of the panel.
    private static int slotX(int index, int slots) {
        int inRow = Math.min(COLUMNS, slots - (index - index % COLUMNS));
        return (WIDTH - inRow * 18) / 2 + 1 + index % COLUMNS * 18;
    }

    private static int slotY(int index) {
        return SLOTS_Y + index / COLUMNS * 18;
    }

    /** Below however many rows of Goober slots are unlocked. */
    public int getPlayerInventoryY() {
        int rows = (gooberSlots + COLUMNS - 1) / COLUMNS;
        return SLOTS_Y + rows * 18 + 18;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack original = slot.getItem();
        ItemStack copy = original.copy();

        if (index < gooberSlots) {
            if (!this.moveItemStackTo(original, gooberSlots, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!canCarry(original) || !this.moveItemStackTo(original, 0, gooberSlots, false)) {
            return ItemStack.EMPTY;
        }

        if (original.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return goober == null || (goober.isAlive() && player.isAlive() && goober.distanceToSqr(player) <= 64.0D);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (goober != null) {
            goober.closeLid();
        }
    }
}
