package yaboichips.rogue_planets.common.entities.workers.augmentor;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;
import yaboichips.rogue_planets.common.entities.goober.GooberData;
import yaboichips.rogue_planets.common.entities.workers.GearMenu;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;
import yaboichips.rogue_planets.common.items.augments.AugmentType;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;
import yaboichips.rogue_planets.core.RPItems;
import yaboichips.rogue_planets.core.RPMenus;

import java.util.ArrayList;
import java.util.List;

/**
 * Installs augments on gear. The blank augments come from the player's inventory and the Goober's
 * bag, and the button pressed decides which ability one becomes.
 */
public class AugmentorMenu extends GearMenu {
    public static final int CENTER_X = 120;
    public static final int GEAR_Y = 42;

    private final DataSlot owned;
    private final DataSlot[] slotCounts = new DataSlot[AugmentTarget.values().length];
    private AugmentTarget shown = AugmentTarget.HELMET;

    public AugmentorMenu(int id, Inventory playerInventory, Container planetInventory, Container armor) {
        this(id, playerInventory, gearIn(planetInventory, armor), true);
    }

    private AugmentorMenu(int id, Inventory playerInventory, Container gear, boolean server) {
        super(RPMenus.AUGMENTOR_MENU.get(), id, playerInventory);
        for (AugmentTarget target : AugmentTarget.values()) {
            addGearSlot(gear, target, CENTER_X, GEAR_Y, () -> shown == target);
        }
        for (AugmentTarget target : AugmentTarget.values()) {
            slotCounts[target.ordinal()] = addDataSlot(!server ? DataSlot.standalone() : new DataSlot() {
                @Override
                public int get() {
                    return AugmentUtil.slotCount(target, PlayerDataUtils.getGearResets((ServerPlayer) player, target));
                }

                @Override
                public void set(int value) {
                }
            });
        }
        this.owned = addDataSlot(!server ? DataSlot.standalone() : new DataSlot() {
            @Override
            public int get() {
                return sources().stream().filter(AugmentorMenu::isAugment).mapToInt(ItemStack::getCount).sum();
            }

            @Override
            public void set(int value) {
            }
        });
    }

    public AugmentorMenu(int id, Inventory inventory, FriendlyByteBuf buf) {
        this(id, inventory, emptyGear(), false);
    }

    /** Which piece's slot is on screen. */
    public void showGear(AugmentTarget target) {
        this.shown = target;
    }

    /** How many augments a piece can hold. */
    public int getSlotCount(AugmentTarget target) {
        return Math.max(1, slotCounts[target.ordinal()].get());
    }

    public int getOwned() {
        return owned.get();
    }

    private static boolean isAugment(ItemStack stack) {
        return stack.is(RPItems.AUGMENT.get());
    }

    // Every stack an augment can be taken from, the player's inventory first.
    private List<ItemStack> sources() {
        List<ItemStack> stacks = new ArrayList<>();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            stacks.add(inventory.getItem(i));
        }
        GooberData goober = player instanceof ServerPlayer serverPlayer ? PlayerDataUtils.getGooberData(serverPlayer) : null;
        if (goober != null) {
            stacks.addAll(goober.getInventory().getItems());
        }
        return stacks;
    }

    // Button ids travel as a single byte, so the pair is packed tightly.
    public static int installButton(AugmentType type, AugmentTarget target) {
        return type.ordinal() * AugmentTarget.values().length + target.ordinal();
    }

    @Override
    public boolean clickMenuButton(Player clicker, int id) {
        int targets = AugmentTarget.values().length;
        if (!(clicker instanceof ServerPlayer) || id < 0 || id >= AugmentType.values().length * targets) return false;
        AugmentType type = AugmentType.values()[id / targets];
        AugmentTarget target = AugmentTarget.values()[id % targets];
        if (!type.isValidFor(target)) return false;

        ItemStack gear = getGear(target);
        if (gear.isEmpty()) {
            clicker.sendSystemMessage(Component.literal("You don't have that item."));
            return false;
        }
        if (AugmentUtil.hasAugment(gear, type)) {
            clicker.sendSystemMessage(Component.literal(type.getDisplayName() + " is already installed."));
            return false;
        }
        if (AugmentUtil.getAugments(gear).size() >= getSlotCount(target)) {
            clicker.sendSystemMessage(Component.literal("That item has no free augment slot."));
            return false;
        }
        ItemStack blank = sources().stream().filter(AugmentorMenu::isAugment).findFirst().orElse(null);
        if (blank == null) {
            clicker.sendSystemMessage(Component.literal("You don't have an augment."));
            return false;
        }
        AugmentUtil.addAugment(gear, type);
        blank.shrink(1);
        clicker.sendSystemMessage(Component.literal("Installed " + type.getDisplayName() + "."));
        return true;
    }
}
