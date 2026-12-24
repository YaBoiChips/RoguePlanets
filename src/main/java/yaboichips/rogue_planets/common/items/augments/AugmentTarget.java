package yaboichips.rogue_planets.common.items.augments;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import yaboichips.rogue_planets.common.items.ExplorerSuit;
import yaboichips.rogue_planets.core.RPItems;
import org.jetbrains.annotations.Nullable;

/**
 * The item slot an augment can be installed into. Ordinals 0-3 are the suit pieces,
 * head to feet.
 */
public enum AugmentTarget {
    HELMET(EquipmentSlot.HEAD, "Helmet"),
    CHESTPLATE(EquipmentSlot.CHEST, "Jacket"),
    LEGGINGS(EquipmentSlot.LEGS, "Pantaloons"),
    BOOTS(EquipmentSlot.FEET, "Boots"),
    PICKAXE(null, "Pickaxe"),
    SWORD(null, "Sword");

    private final EquipmentSlot equipmentSlot;
    private final String label;

    AugmentTarget(@Nullable EquipmentSlot equipmentSlot, String label) {
        this.equipmentSlot = equipmentSlot;
        this.label = label;
    }

    @Nullable
    public EquipmentSlot getEquipmentSlot() {
        return equipmentSlot;
    }

    public String getLabel() {
        return label;
    }

    /** Whether this stack is the planet gear this target refers to. */
    public boolean matches(ItemStack stack) {
        return switch (this) {
            case PICKAXE -> stack.is(RPItems.PLANETEER_PICKAXE.get());
            case SWORD -> stack.is(RPItems.PLANETEER_SWORD.get());
            default -> stack.getItem() instanceof ExplorerSuit suit && suit.getEquipmentSlot() == equipmentSlot;
        };
    }
}
