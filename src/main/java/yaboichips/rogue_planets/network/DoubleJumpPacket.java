package yaboichips.rogue_planets.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.network.NetworkEvent;
import yaboichips.rogue_planets.common.items.augments.AugmentType;
import yaboichips.rogue_planets.common.items.augments.AugmentUtil;
import yaboichips.rogue_planets.events.AugmentEvents;

import java.util.function.Supplier;

/** Sent by a client that has just jumped in mid-air; only it knows how it was moving. */
public class DoubleJumpPacket {

    public DoubleJumpPacket() {
    }

    public static void encode(DoubleJumpPacket packet, FriendlyByteBuf buf) {
    }

    public static DoubleJumpPacket decode(FriendlyByteBuf buf) {
        return new DoubleJumpPacket();
    }

    public static void handle(DoubleJumpPacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player == null || player.onGround()) return;
            if (!AugmentUtil.hasAugment(player.getItemBySlot(EquipmentSlot.FEET), AugmentType.DOUBLE_JUMP)) return;

            if (AugmentEvents.useDoubleJump(player)) {
                player.resetFallDistance();
            }
        });
        context.setPacketHandled(true);
    }
}
