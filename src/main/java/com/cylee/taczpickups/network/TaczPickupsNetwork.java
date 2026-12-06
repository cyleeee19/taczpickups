package com.cylee.taczpickups.network;

import com.cylee.taczpickups.TaczPickups;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class TaczPickupsNetwork {
    private static final String PROTOCOL_VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TaczPickups.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private TaczPickupsNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(
                0,
                AmmoPickupNotifyPacket.class,
                AmmoPickupNotifyPacket::encode,
                AmmoPickupNotifyPacket::decode,
                AmmoPickupNotifyPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT)
        );
    }

    public static void sendAmmoPickupNotify(ServerPlayer player, int amount) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new AmmoPickupNotifyPacket(amount));
    }
}
