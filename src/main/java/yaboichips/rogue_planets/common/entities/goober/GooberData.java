package yaboichips.rogue_planets.common.entities.goober;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import yaboichips.rogue_planets.common.containers.SaveableSimpleContainer;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Everything about a player's Goober that has to outlive the entity. Planet dimensions are thrown
 * away after each trip, so the inventory and upgrades live in the player's capability and the
 * entity is only a body that reads from here.
 */
public class GooberData {
    public static final int BASE_SLOTS = 5;
    public static final int SLOTS_PER_UPGRADE = 5;
    public static final int MAX_SLOTS = 40;
    public static final int MAX_NAME_LENGTH = 32;

    private final SaveableSimpleContainer inventory = new SaveableSimpleContainer(MAX_SLOTS);
    private final int[] levels = new int[GooberUpgrade.values().length];

    // What the Goober was carrying when the current trip started, restored if the owner dies.
    private ListTag tripSnapshot = new ListTag();
    private boolean onTrip;
    @Nullable
    private UUID activeGoober;
    // Empty until the player picks one in the Planeteer Manual.
    private String name = "";

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = cleanName(name);
    }

    /** What their Goober is called in the world, falling back on whose it is. */
    public String getDisplayName(String ownerName) {
        return name.isEmpty() ? defaultName(ownerName) : name;
    }

    public static String defaultName(String ownerName) {
        return ownerName + "'s Goober";
    }

    /** Drops formatting codes and other characters that can't be typed, and keeps it short. */
    public static String cleanName(String name) {
        String clean = SharedConstants.filterText(name).strip();
        return clean.length() <= MAX_NAME_LENGTH ? clean : clean.substring(0, MAX_NAME_LENGTH).strip();
    }

    public SaveableSimpleContainer getInventory() {
        return inventory;
    }

    public int getLevel(GooberUpgrade upgrade) {
        return levels[upgrade.ordinal()];
    }

    public void setLevel(GooberUpgrade upgrade, int level) {
        levels[upgrade.ordinal()] = level;
    }

    public int getSlotCount() {
        return Math.min(MAX_SLOTS, BASE_SLOTS + getLevel(GooberUpgrade.STORAGE) * SLOTS_PER_UPGRADE);
    }

    public boolean canFight() {
        return getLevel(GooberUpgrade.COMBAT) > 0;
    }

    /** The one Goober entity that is currently allowed to exist for this player. */
    @Nullable
    public UUID getActiveGoober() {
        return activeGoober;
    }

    public boolean isOnTrip() {
        return onTrip;
    }

    public void startTrip(UUID goober) {
        tripSnapshot = inventory.createTag();
        onTrip = true;
        activeGoober = goober;
    }

    /** The owner made it off the planet: whatever is still in the bag is kept. */
    public void endTrip() {
        tripSnapshot = new ListTag();
        onTrip = false;
        activeGoober = null;
    }

    /**
     * The owner died on the planet. The Goober's bag goes back to how it was on arrival, the same
     * way the planet inventory does, so it can't be used to save loot or duplicate gear.
     */
    public void loseTrip() {
        if (!onTrip) return;
        inventory.fromTag(tripSnapshot);
        endTrip();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put("Inventory", inventory.createTag());
        CompoundTag upgrades = new CompoundTag();
        for (GooberUpgrade upgrade : GooberUpgrade.values()) {
            upgrades.putInt(upgrade.getId(), getLevel(upgrade));
        }
        tag.put("Upgrades", upgrades);
        tag.put("TripSnapshot", tripSnapshot.copy());
        tag.putBoolean("OnTrip", onTrip);
        tag.putString("Name", name);
        if (activeGoober != null) {
            tag.putUUID("ActiveGoober", activeGoober);
        }
        return tag;
    }

    public void load(CompoundTag tag) {
        inventory.fromTag(tag.getList("Inventory", Tag.TAG_COMPOUND));
        CompoundTag upgrades = tag.getCompound("Upgrades");
        for (GooberUpgrade upgrade : GooberUpgrade.values()) {
            setLevel(upgrade, upgrades.getInt(upgrade.getId()));
        }
        tripSnapshot = tag.getList("TripSnapshot", Tag.TAG_COMPOUND).copy();
        onTrip = tag.getBoolean("OnTrip");
        name = tag.getString("Name");
        activeGoober = tag.hasUUID("ActiveGoober") ? tag.getUUID("ActiveGoober") : null;
    }
}
