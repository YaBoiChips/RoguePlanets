package yaboichips.rogue_planets.capabilties.player;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.util.INBTSerializable;
import yaboichips.rogue_planets.common.containers.PlanetArmorContainer;
import yaboichips.rogue_planets.common.containers.PlanetInventoryContainer;
import yaboichips.rogue_planets.common.containers.SaveableSimpleContainer;
import yaboichips.rogue_planets.common.entities.goober.GooberData;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;

import java.util.Set;

public interface IPlayerData extends INBTSerializable<CompoundTag> {

    PlanetInventoryContainer getPlanetContainer();

    PlanetArmorContainer getArmorContainer();


    void setArmorContainer(PlanetArmorContainer armorContainer);


    void setPlanetContainer(PlanetInventoryContainer container);

    SaveableSimpleContainer getSavedInventory();

    void setSavedInventory(SaveableSimpleContainer playerInventory);

    boolean isInventoryStashed();

    void setInventoryStashed(boolean stashed);

    boolean isEquipmentStashed();

    void setEquipmentStashed(boolean stashed);

    Set<String> getMerchantFavorites();

    /** How many lay offs this piece of gear has been at the required level for. */
    int getGearResets(AugmentTarget target);

    void addGearReset(AugmentTarget target);

    /** The planets this player has been on and left, alive or not, which they can't go back to. */
    Set<String> getLeftPlanets();

    boolean getIsInitiated();

    void setIsInitiated(boolean isInitiated);

    int getCredits();

    void setCredits(int credits);


    int getO2();


    void setO2(int o2);


    void addO2(int o2);


    GooberData getGooberData();

    /** Records what the client is about to be told, or returns false if it already knows. */
    boolean markSynced();
}
