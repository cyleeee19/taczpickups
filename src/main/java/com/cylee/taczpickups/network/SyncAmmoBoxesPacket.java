package com.cylee.taczpickups.network;

import com.cylee.taczpickups.config.AmmoBoxDefinition;
import com.cylee.taczpickups.config.AmmoBoxRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.List;
import java.util.function.Supplier;

public record SyncAmmoBoxesPacket(List<AmmoBoxDefinition> definitions) {
    public static void encode(SyncAmmoBoxesPacket msg, FriendlyByteBuf buf) {
        buf.writeCollection(msg.definitions, (b, def) -> def.writeToNetwork(b));
    }

    public static SyncAmmoBoxesPacket decode(FriendlyByteBuf buf) {
        return new SyncAmmoBoxesPacket(buf.readList(AmmoBoxDefinition::readFromNetwork));
    }

    public static void handle(SyncAmmoBoxesPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                Dist.CLIENT,
                () -> () -> AmmoBoxRegistry.applySynced(msg.definitions)
        ));
        ctx.setPacketHandled(true);
    }
}
