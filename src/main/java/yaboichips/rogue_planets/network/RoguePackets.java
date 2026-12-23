package yaboichips.rogue_planets.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import static yaboichips.rogue_planets.RoguePlanets.MODID;

public class RoguePackets {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static void registerPackets() {
        int packetId = 0;

        CHANNEL.registerMessage(
                packetId++,
                OpenPlaneteerGUIPacket.class,
                OpenPlaneteerGUIPacket::encode,
                OpenPlaneteerGUIPacket::decode,
                OpenPlaneteerGUIPacket::handle
        );
        CHANNEL.registerMessage(
                packetId++,
                SendPlayerDataPacket.class,
                SendPlayerDataPacket::encode,
                SendPlayerDataPacket::decode,
                SendPlayerDataPacket::handle
        );
        CHANNEL.registerMessage(
                packetId++,
                DoubleJumpPacket.class,
                DoubleJumpPacket::encode,
                DoubleJumpPacket::decode,
                DoubleJumpPacket::handle
        );
        CHANNEL.registerMessage(
                packetId++,
                OpenPocketsPacket.class,
                OpenPocketsPacket::encode,
                OpenPocketsPacket::decode,
                OpenPocketsPacket::handle
        );
        CHANNEL.registerMessage(
                packetId++,
                RenameGooberPacket.class,
                RenameGooberPacket::encode,
                RenameGooberPacket::decode,
                RenameGooberPacket::handle
        );
    }
    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
