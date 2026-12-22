package yaboichips.rogue_planets.common.entities.workers;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;

import java.util.function.BooleanSupplier;

/**
 * Base for worker screens that improve the planet gear in storage. The player's inventory isn't
 * shown; there is one display-only slot per piece of gear, so the client can see what it has.
 */
public abstract class GearMenu extends AbstractContainerMenu {
    public final Player player;

    protected GearMenu(MenuType<?> type, int id, Inventory playerInventory) {
        super(type, id);
        this.player = playerInventory.player;
    }

    /** What the client starts with; slot syncing fills it in. */
    protected static Container emptyGear() {
        return new SimpleContainer(AugmentTarget.values().length);
    }

    /** A live view of the gear in storage, indexed by {@link AugmentTarget}. */
    protected static Container gearIn(Container inventory, Container armor) {
        return new SimpleContainer(AugmentTarget.values().length) {
            @Override
            public ItemStack getItem(int index) {
                return AugmentUtil.getTargetItem(AugmentTarget.values()[index], armor, inventory);
            }

            @Override
            public void setItem(int index, ItemStack stack) {
            }
        };
    }

    /** Gear slots must be added first and in {@link AugmentTarget} order. */
    protected void addGearSlot(Container gear, AugmentTarget target, int x, int y, BooleanSupplier shown) {
        this.addSlot(new Slot(gear, target.ordinal(), x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return false;
            }

            @Override
            public boolean isActive() {
                return shown.getAsBoolean();
            }
        });
    }

    public ItemStack getGear(AugmentTarget target) {
        return this.getSlot(target.ordinal()).getItem();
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
