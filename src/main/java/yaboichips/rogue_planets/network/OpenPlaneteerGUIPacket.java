package yaboichips.rogue_planets.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import yaboichips.rogue_planets.client.ClientPacketHandler;

import java.util.function.Supplier;

public class OpenPlaneteerGUIPacket {
    public final int credits;
    /** The name they gave their Goober, or empty if it still has the default one. */
    public final String gooberName;

    public OpenPlaneteerGUIPacket(int credits, String gooberName) {
        this.credits = credits;
        this.gooberName = gooberName;
    }

    // Encode packet data to buffer
    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(credits);
        buf.writeUtf(gooberName);
    }

    // Decode packet data from buffer
    public static OpenPlaneteerGUIPacket decode(FriendlyByteBuf buf) {
        return new OpenPlaneteerGUIPacket(buf.readInt(), buf.readUtf());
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
