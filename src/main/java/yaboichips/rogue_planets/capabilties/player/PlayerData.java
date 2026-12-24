package yaboichips.rogue_planets.capabilties.player;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import yaboichips.rogue_planets.common.containers.PlanetArmorContainer;
import yaboichips.rogue_planets.common.containers.PlanetInventoryContainer;
import yaboichips.rogue_planets.common.containers.SaveableSimpleContainer;
import yaboichips.rogue_planets.common.entities.goober.GooberData;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class PlayerData implements IPlayerData{
    /** A full tank: what arriving on a planet grants. */
    public static final int MAX_O2 = 19000;

    public boolean isInitiated;
    public int credits;
    public int o2;

    public PlanetInventoryContainer planetInventory;
    private PlanetArmorContainer armorContainer;
    private SaveableSimpleContainer playerInventory;
    // True from the moment the overworld inventory is swapped out until it has been given back.
    private boolean inventoryStashed;
    // Whether armor and off-hand are in there too; trips started before they were swapped lack them.
    private boolean equipmentStashed;
    private final GooberData gooberData = new GooberData();
    private final Set<String> merchantFavorites = new LinkedHashSet<>();
    // Every planet gets a new name, so an entry never gets in the way of a later one.
    private final Set<String> leftPlanets = new LinkedHashSet<>();
    // Survives lay offs, unlike the gear itself.
    private final Map<AugmentTarget, Integer> gearResets = new EnumMap<>(AugmentTarget.class);


    // What the client was last told. Never saved, so a login or respawn is always told afresh.
    private int syncedCredits = Integer.MIN_VALUE;
    private int syncedO2 = Integer.MIN_VALUE;

    public PlayerData() {
        this.planetInventory = new PlanetInventoryContainer();
        this.armorContainer = new PlanetArmorContainer();
        // 36 main slots, 4 armor and 1 off-hand, in the same order the player inventory uses.
        this.playerInventory = new SaveableSimpleContainer(41);
    }


    public PlanetInventoryContainer getPlanetContainer() {
        return this.planetInventory;
    }

    public PlanetArmorContainer getArmorContainer() {
        return armorContainer;
    }

    public void setArmorContainer(PlanetArmorContainer armorContainer) {
        this.armorContainer = armorContainer;
    }


    public void setPlanetContainer(PlanetInventoryContainer container) {
        this.planetInventory = container;
    }

    public SaveableSimpleContainer getSavedInventory() {
        return playerInventory;
    }

    public void setSavedInventory(SaveableSimpleContainer playerInventory) {
        this.playerInventory = playerInventory;
    }

    public boolean isInventoryStashed() {
        return inventoryStashed;
    }

    public void setInventoryStashed(boolean stashed) {
        this.inventoryStashed = stashed;
    }

    public boolean isEquipmentStashed() {
        return equipmentStashed;
    }

    public void setEquipmentStashed(boolean stashed) {
        this.equipmentStashed = stashed;
    }
    public boolean getIsInitiated() {
        return this.isInitiated;
    }

    public void setIsInitiated(boolean isInitiated) {
        this.isInitiated = isInitiated;
    }

    public int getCredits() {
        return credits;
    }


    public void setCredits(int credits) {
        this.credits = credits;
    }


    public int getO2() {
        return o2;
    }


    public void setO2(int o2) {
        this.o2 = o2;
    }


    public void addO2(int o2) {
        this.o2 += o2;
    }


    @Override
    public Set<String> getMerchantFavorites() {
        return merchantFavorites;
    }


    @Override
    public Set<String> getLeftPlanets() {
        return leftPlanets;
    }

    @Override
    public int getGearResets(AugmentTarget target) {
        return gearResets.getOrDefault(target, 0);
    }

    @Override
    public void addGearReset(AugmentTarget target) {
        gearResets.merge(target, 1, Integer::sum);
    }


    @Override
    public GooberData getGooberData() {
        return gooberData;
    }


    @Override
    public boolean markSynced() {
        if (credits == syncedCredits && o2 == syncedO2) return false;
        syncedCredits = credits;
        syncedO2 = o2;
        return true;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.put("PlanetInventory", this.planetInventory.createTag());
        tag.put("ArmorPlanetInventory", this.armorContainer.createTag());
        tag.put("SavedPlayerInventory", playerInventory.createTag());
        tag.putBoolean("InventoryStashed", isInventoryStashed());
        tag.putBoolean("EquipmentStashed", isEquipmentStashed());
        tag.putBoolean("Initiated", getIsInitiated());
        tag.putInt("Credits", getCredits());
        tag.putInt("O2", getO2());
        tag.put("Goober", gooberData.save());
        ListTag favorites = new ListTag();
        merchantFavorites.forEach(id -> favorites.add(StringTag.valueOf(id)));
        tag.put("MerchantFavorites", favorites);
        ListTag left = new ListTag();
        leftPlanets.forEach(planet -> left.add(StringTag.valueOf(planet)));
        tag.put("LeftPlanets", left);
        CompoundTag resets = new CompoundTag();
        gearResets.forEach((target, count) -> resets.putInt(target.name(), count));
        tag.put("GearResets", resets);
        return tag;
    }
    @Override
    public void deserializeNBT(CompoundTag tag) {
        if (tag.contains("PlanetInventory")) {
            this.planetInventory.fromTag(tag.getList("PlanetInventory", 10));
        }
        if (tag.contains("ArmorPlanetInventory")) {
            this.armorContainer.fromTag(tag.getList("ArmorPlanetInventory", 10));
        }
        if (tag.contains("SavedPlayerInventory")) {
            this.playerInventory.fromTag(tag.getList("SavedPlayerInventory", 10));
        }
        if (tag.contains("InventoryStashed")) {
            this.setInventoryStashed(tag.getBoolean("InventoryStashed"));
        }
        if (tag.contains("EquipmentStashed")) {
            this.setEquipmentStashed(tag.getBoolean("EquipmentStashed"));
        }
        if (tag.contains("Initiated")) {
            this.setIsInitiated(tag.getBoolean("Initiated"));
        }
        if (tag.contains("Credits")) {
            this.setCredits(tag.getInt("Credits"));
        }
        if (tag.contains("O2")) {
            this.setO2(tag.getInt("O2"));
        }
        if (tag.contains("Goober")) {
            this.gooberData.load(tag.getCompound("Goober"));
        }
        if (tag.contains("GearResets")) {
            this.gearResets.clear();
            CompoundTag resets = tag.getCompound("GearResets");
            for (AugmentTarget target : AugmentTarget.values()) {
                if (resets.contains(target.name())) this.gearResets.put(target, resets.getInt(target.name()));
            }
        }
        if (tag.contains("LeftPlanets")) {
            this.leftPlanets.clear();
            ListTag left = tag.getList("LeftPlanets", Tag.TAG_STRING);
            for (int i = 0; i < left.size(); i++) {
                this.leftPlanets.add(left.getString(i));
            }
        }
        if (tag.contains("MerchantFavorites")) {
            this.merchantFavorites.clear();
            ListTag favorites = tag.getList("MerchantFavorites", Tag.TAG_STRING);
            for (int i = 0; i < favorites.size(); i++) {
                this.merchantFavorites.add(favorites.getString(i));
            }
        }
    }
}
