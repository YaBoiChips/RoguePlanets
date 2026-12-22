package yaboichips.rogue_planets.capabilties.player;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import yaboichips.rogue_planets.capabilties.RogueCapabilities;
import yaboichips.rogue_planets.network.RoguePackets;
import yaboichips.rogue_planets.network.SendPlayerDataPacket;
import yaboichips.rogue_planets.common.containers.PlanetArmorContainer;
import yaboichips.rogue_planets.common.containers.PlanetInventoryContainer;
import yaboichips.rogue_planets.common.containers.SaveableSimpleContainer;
import yaboichips.rogue_planets.common.entities.goober.GooberData;
import yaboichips.rogue_planets.common.items.augments.AugmentTarget;

import java.util.HashSet;
import java.util.Set;

public class PlayerDataUtils {
    public static void setInitiated(ServerPlayer player, boolean value) {
        player.getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(cap -> {
            cap.setIsInitiated(value);
        });
    }

    public static boolean getIsInitiated(ServerPlayer player) {
        return player.getCapability(RogueCapabilities.PLAYER_DATA).map(IPlayerData::getIsInitiated).orElse(false);
    }

    public static int getCredits(ServerPlayer player) {
        return player.getCapability(RogueCapabilities.PLAYER_DATA).map(IPlayerData::getCredits).orElse(0);
    }

    public static void addCredits(ServerPlayer player, int value) {
        player.getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(cap -> {
            cap.setCredits(cap.getCredits() + value);
        });
    }

    public static void subCredits(ServerPlayer player, int value) {
        player.getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(cap -> {
            cap.setCredits(cap.getCredits() - value);
        });
    }

    public static void setO2(ServerPlayer player, int value) {
        player.getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(cap -> {
            cap.setO2(value);
        });
    }

    public static int getO2(ServerPlayer player) {
        return player.getCapability(RogueCapabilities.PLAYER_DATA).map(IPlayerData::getO2).orElse(0);
    }

    public static void subO2(ServerPlayer player, int value) {
        player.getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(cap -> {
            cap.setO2(cap.getO2() - value);
        });
    }

    public static void setPlanetContainer(ServerPlayer player, PlanetInventoryContainer value) {
        player.getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(cap -> {
            cap.setPlanetContainer(value);
        });
    }

    public static PlanetInventoryContainer getPlanetContainer(ServerPlayer player) {
        return player.getCapability(RogueCapabilities.PLAYER_DATA).map(IPlayerData::getPlanetContainer).orElse(null);
    }

    public static void setArmorContainer(ServerPlayer player, PlanetArmorContainer value) {
        player.getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(cap -> {
            cap.setArmorContainer(value);
        });
    }

    public static PlanetArmorContainer getArmorContainer(ServerPlayer player) {
        return player.getCapability(RogueCapabilities.PLAYER_DATA).map(IPlayerData::getArmorContainer).orElse(null);
    }

    /** Tells the client its O2 and credits, if either has changed since it was last told. */
    public static void syncToClient(ServerPlayer player) {
        player.getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(cap -> {
            if (cap.markSynced()) {
                RoguePackets.sendToPlayer(new SendPlayerDataPacket(cap.getO2(), cap.getCredits()), player);
            }
        });
    }

    /** Puts the whole overworld inventory aside. Call before loading the planet loadout over it. */
    public static void stashInventory(ServerPlayer player) {
        player.getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(cap -> {
            // Stashing twice would save the planet kit over the player's own things.
            if (cap.isInventoryStashed()) return;
            Inventory inventory = player.getInventory();
            SaveableSimpleContainer saved = new SaveableSimpleContainer(inventory.getContainerSize());
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                saved.setItem(i, inventory.getItem(i).copy());
            }
            cap.setSavedInventory(saved);
            cap.setInventoryStashed(true);
            cap.setEquipmentStashed(true);
        });
    }

    /** Puts the overworld inventory back. Whatever the player carried on the planet is gone. */
    public static void restoreInventory(ServerPlayer player) {
        player.getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(cap -> {
            if (!cap.isInventoryStashed()) return;
            SaveableSimpleContainer saved = cap.getSavedInventory();
            Inventory inventory = player.getInventory();
            // If armor and off-hand were never put aside, leave what the player is wearing alone.
            int slots = cap.isEquipmentStashed() ? inventory.getContainerSize() : inventory.items.size();
            for (int i = 0; i < slots; i++) {
                inventory.setItem(i, saved.getItem(i).copy());
            }
            cap.setInventoryStashed(false);
            cap.setEquipmentStashed(false);
        });
    }

    public static boolean hasStashedInventory(ServerPlayer player) {
        return player.getCapability(RogueCapabilities.PLAYER_DATA).map(IPlayerData::isInventoryStashed).orElse(false);
    }

    /** The player's saved set itself, so changing it changes what is saved. */
    public static Set<String> getMerchantFavorites(ServerPlayer player) {
        return player.getCapability(RogueCapabilities.PLAYER_DATA).map(IPlayerData::getMerchantFavorites).orElseGet(HashSet::new);
    }

    public static int getGearResets(ServerPlayer player, AugmentTarget target) {
        return player.getCapability(RogueCapabilities.PLAYER_DATA).map(cap -> cap.getGearResets(target)).orElse(0);
    }

    public static void addGearReset(ServerPlayer player, AugmentTarget target) {
        player.getCapability(RogueCapabilities.PLAYER_DATA).ifPresent(cap -> cap.addGearReset(target));
    }

    public static GooberData getGooberData(ServerPlayer player) {
        return player.getCapability(RogueCapabilities.PLAYER_DATA).map(IPlayerData::getGooberData).orElse(null);
    }
}
