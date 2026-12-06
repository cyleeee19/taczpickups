package com.cylee.taczpickups.network;

import com.cylee.taczpickups.client.AmmoPickupHudOverlay;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record AmmoPickupNotifyPacket(int amount) {
    public static void encode(AmmoPickupNotifyPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.amount);
    }

    public static AmmoPickupNotifyPacket decode(FriendlyByteBuf buf) {
        return new AmmoPickupNotifyPacket(buf.readVarInt());
    }

    public static void handle(AmmoPickupNotifyPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                Dist.CLIENT,
                () -> () -> AmmoPickupHudOverlay.show(msg.amount)
        ));
        ctx.setPacketHandled(true);
    }
}
