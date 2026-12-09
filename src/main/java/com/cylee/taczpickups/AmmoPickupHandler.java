package com.cylee.taczpickups;

import com.cylee.taczpickups.item.AmmoPickupItem;
import com.cylee.taczpickups.network.TaczPickupsNetwork;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = TaczPickups.MODID)
public final class AmmoPickupHandler {
    private static final String MARKER = "TaczPickupsReservePickup";
    private AmmoPickupHandler() {}

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity entity)) return;
        ItemStack stack = entity.getItem();
        if (!stack.is(TaczPickups.AMMO_PICKUP.get())) return;
        if (AmmoPickupItem.getDisplayAmmoId(stack) != null) return;
        ItemStack copy = stack.copy();
        if (AmmoPickupItem.assignRandomDisplayAmmo(copy, event.getLevel().getRandom())) {
            entity.setItem(copy);
        }
    }

    @SubscribeEvent
    public static void pickup(EntityItemPickupEvent event) {
        ItemEntity entity = event.getItem();
        var dropped = entity.getItem();
        if (!dropped.is(TaczPickups.AMMO_PICKUP.get())) return;
        event.setCanceled(true);
        Player player = event.getEntity();
        if (player.level().isClientSide || !(player.getMainHandItem().getItem() instanceof IGun gun)) return;
        var stack = player.getMainHandItem();
        var index = TimelessAPI.getCommonGunIndex(gun.getGunId(stack)).orElse(null);
        if (index == null || index.getGunData() == null) return;
        int mag = Math.max(0, index.getGunData().getAmmoAmount());
        int max = mag * GunAmmoInitializer.getMaxReserveMagazines(index);
        gun.setMaxDummyAmmoAmount(stack, max);
        int grant = Math.min((mag + 1) / 2, Math.max(0, max - gun.getDummyAmmoAmount(stack)));
        if (grant == 0) return;
        gun.addDummyAmmoAmount(stack, grant);
        dropped.shrink(1);
        if (dropped.isEmpty()) entity.discard();
        player.getInventory().setChanged();

        playPickupSounds(player);
        if (player instanceof ServerPlayer serverPlayer) {
            TaczPickupsNetwork.sendAmmoPickupNotify(serverPlayer, grant);
        }
    }

    public static void playPickupSounds(Player player) {
        var level = player.level();
        var random = level.getRandom();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 0.8F, 0.85F + random.nextFloat() * 0.3F);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ARMOR_EQUIP_CHAIN, SoundSource.PLAYERS, 0.8F, 0.85F + random.nextFloat() * 0.3F);
    }
}
