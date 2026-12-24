package yaboichips.rogue_planets.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import yaboichips.rogue_planets.capabilties.player.PlayerDataUtils;
import yaboichips.rogue_planets.common.entities.goober.GooberData;
import yaboichips.rogue_planets.common.entities.goober.GooberEntity;

import java.util.function.Supplier;

/** Sent from the Planeteer Manual. An empty name goes back to the default one. */
public class RenameGooberPacket {
    private final String name;

    public RenameGooberPacket(String name) {
        this.name = name;
    }

    public static void encode(RenameGooberPacket packet, FriendlyByteBuf buf) {
        buf.writeUtf(packet.name, GooberData.MAX_NAME_LENGTH);
    }

    public static RenameGooberPacket decode(FriendlyByteBuf buf) {
        return new RenameGooberPacket(buf.readUtf(GooberData.MAX_NAME_LENGTH));
    }

    public static void handle(RenameGooberPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null) return;
            GooberData data = PlayerDataUtils.getGooberData(player);
            if (data == null) return;
            data.setName(packet.name);

            // One that is already out changes its name tag straight away.
            if (data.getActiveGoober() != null
                    && player.serverLevel().getEntity(data.getActiveGoober()) instanceof GooberEntity goober) {
                goober.setCustomName(Component.literal(data.getDisplayName(player.getGameProfile().getName())));
            }
        });
        context.setPacketHandled(true);
    }
}
