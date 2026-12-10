package com.cylee.taczpickups.network;

import com.cylee.taczpickups.TaczPickups;
import com.cylee.taczpickups.config.AmmoBoxRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.List;
import java.util.Optional;

public final class TaczPickupsNetwork {
    private static final String PROTOCOL_VERSION = "2";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TaczPickups.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private TaczPickupsNetwork() {}

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(
                id++,
                AmmoPickupNotifyPacket.class,
                AmmoPickupNotifyPacket::encode,
                AmmoPickupNotifyPacket::decode,
                AmmoPickupNotifyPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
        CHANNEL.registerMessage(
                id++,
                SyncAmmoBoxesPacket.class,
                SyncAmmoBoxesPacket::encode,
                SyncAmmoBoxesPacket::decode,
                SyncAmmoBoxesPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    public static void sendAmmoPickupNotify(ServerPlayer player, int amount) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new AmmoPickupNotifyPacket(amount));
    }

    public static void syncAmmoBoxesToPlayer(ServerPlayer player) {
        CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new SyncAmmoBoxesPacket(List.copyOf(AmmoBoxRegistry.getAllServer()))
        );
    }

    public static void syncAmmoBoxesToAll() {
        CHANNEL.send(
                PacketDistributor.ALL.noArg(),
                new SyncAmmoBoxesPacket(List.copyOf(AmmoBoxRegistry.getAllServer()))
        );
    }
}
