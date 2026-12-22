package yaboichips.rogue_planets.common.items.augments;

import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Augments live directly in the item's NBT ("Augments", a list of {@link AugmentType} names) instead
 * of a capability, so there's exactly one source of truth and no syncing to worry about.
 */
public class AugmentUtil {
    // Resets a piece needs behind it for each slot.
    private static final int[] RESETS_FOR_SLOT = {0, 3, 6};

    private static final String TAG = "Augments";
    // Gear from when a piece could only hold one has its name here instead.
    private static final String SINGLE_TAG = "Augment";

    private AugmentUtil() {
    }

    /**
     * How many augments a piece can hold. A slot no ability could fill doesn't count, so the helmet
     * stops at two.
     */
    public static int slotCount(AugmentTarget target, int resets) {
        int slots = 0;
        for (int needed : RESETS_FOR_SLOT) {
            if (resets >= needed) slots++;
        }
        int abilities = 0;
        for (AugmentType type : AugmentType.values()) {
            if (type.isValidFor(target)) abilities++;
        }
        return Math.min(slots, abilities);
    }

    /** The abilities installed on an item, in the order they went in. */
    public static List<AugmentType> getAugments(ItemStack stack) {
        List<AugmentType> augments = new ArrayList<>();
        if (stack.isEmpty() || !stack.hasTag()) return augments;

        addByName(augments, stack.getTag().getString(SINGLE_TAG));
        ListTag names = stack.getTag().getList(TAG, Tag.TAG_STRING);
        for (int i = 0; i < names.size(); i++) {
            addByName(augments, names.getString(i));
        }
        return augments;
    }

    private static void addByName(List<AugmentType> augments, String name) {
        for (AugmentType type : AugmentType.values()) {
            if (type.name().equals(name) && !augments.contains(type)) augments.add(type);
        }
    }

    public static boolean hasAugment(ItemStack stack, AugmentType type) {
        return getAugments(stack).contains(type);
    }

    /** How many worn pieces are stretching the O2 supply. */
    public static int extraTanks(LivingEntity wearer) {
        int tanks = 0;
        if (hasAugment(wearer.getItemBySlot(EquipmentSlot.HEAD), AugmentType.EXTRA_TANK)) tanks++;
        if (hasAugment(wearer.getItemBySlot(EquipmentSlot.CHEST), AugmentType.EXTRA_TANK)) tanks++;
        return tanks;
    }

    public static void addAugment(ItemStack stack, AugmentType type) {
        List<AugmentType> augments = getAugments(stack);
        if (augments.contains(type)) return;
        augments.add(type);

        ListTag names = new ListTag();
        augments.forEach(augment -> names.add(StringTag.valueOf(augment.name())));
        stack.getOrCreateTag().put(TAG, names);
        stack.getTag().remove(SINGLE_TAG);
    }

    /** Strips every augment off an item and says how many there were. */
    public static int clearAugments(ItemStack stack) {
        int count = getAugments(stack).size();
        if (stack.hasTag()) {
            stack.getTag().remove(TAG);
            stack.getTag().remove(SINGLE_TAG);
        }
        return count;
    }

    /**
     * The live stack in storage for a given target, or empty. Looks through both containers by item,
     * so it doesn't matter which slot a piece ended up in. Not a copy.
     */
    public static ItemStack getTargetItem(AugmentTarget target, Container armor, Container inventory) {
        for (Container storage : new Container[]{armor, inventory}) {
            for (int i = 0; i < storage.getContainerSize(); i++) {
                ItemStack stack = storage.getItem(i);
                if (target.matches(stack)) {
                    return stack;
                }
            }
        }
        return ItemStack.EMPTY;
    }
}
