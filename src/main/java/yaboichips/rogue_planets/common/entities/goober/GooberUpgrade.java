package yaboichips.rogue_planets.common.entities.goober;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * The upgrade paths the Mechanic sells, one per column of their GUI. A path with a max level of 0
 * is a placeholder: give it a name, levels and costs here when it gets designed.
 */
public enum GooberUpgrade {
    STORAGE("storage", "Storage", "+" + GooberData.SLOTS_PER_UPGRADE + " slots", Items.CHEST,
            (GooberData.MAX_SLOTS - GooberData.BASE_SLOTS) / GooberData.SLOTS_PER_UPGRADE, 100, 50),
    COMBAT("combat", "Combat", "Bites foes", Items.IRON_SWORD, 10, 250, 50),
    PATH_THREE("path_three", "???", "", Items.BARRIER, 0, 0, 0),
    PATH_FOUR("path_four", "???", "", Items.BARRIER, 0, 0, 0);

    private final String id;
    private final String label;
    private final String description;
    private final Item icon;
    private final int maxLevel;
    private final int baseCost;
    private final int costStep;

    GooberUpgrade(String id, String label, String description, Item icon, int maxLevel, int baseCost, int costStep) {
        this.id = id;
        this.label = label;
        this.description = description;
        this.icon = icon;
        this.maxLevel = maxLevel;
        this.baseCost = baseCost;
        this.costStep = costStep;
    }

    /** Key this path's level is saved under, so keep it stable once players own levels. */
    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    public Item getIcon() {
        return icon;
    }

    public int getMaxLevel() {
        return maxLevel;
    }

    /** Credits needed to go from {@code currentLevel} to the next one. */
    public int getCost(int currentLevel) {
        return baseCost + costStep * currentLevel;
    }
}
