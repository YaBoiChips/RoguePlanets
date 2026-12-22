package yaboichips.rogue_planets.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import yaboichips.rogue_planets.client.ClientPacketHandler;

import java.util.function.Supplier;

public class OpenPlaneteerGUIPacket {
    public final int credits;
    public OpenPlaneteerGUIPacket(int credits) {
        this.credits = credits;
    }

    // Encode packet data to buffer
    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(credits);
    }

    // Decode packet data from buffer
    public static OpenPlaneteerGUIPacket decode(FriendlyByteBuf buf) {
        return new OpenPlaneteerGUIPacket(buf.readInt());
    }

    // Handle the packet
    public static void handle(OpenPlaneteerGUIPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            if (context.getDirection().getReceptionSide().isClient()) {
                ClientPacketHandler.handle(packet);
            }
        });
        context.setPacketHandled(true);
    }
}
