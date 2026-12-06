package com.cylee.taczpickups;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Seeds each gun stack once when it enters a player's inventory. */
@Mod.EventBusSubscriber(modid = TaczPickups.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GunAmmoInitializer {
    private static final String INITIALIZED_TAG = "TaczPickupsAmmoInitialized";

    public static final int maxReserveMagazines = 2;

    private GunAmmoInitializer() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        Player player = event.player;
        boolean changed = false;
        for (ItemStack stack : player.getInventory().items) {
            changed |= initialize(stack);
        }
        for (ItemStack stack : player.getInventory().armor) {
            changed |= initialize(stack);
        }
        for (ItemStack stack : player.getInventory().offhand) {
            changed |= initialize(stack);
        }
        if (changed) {
            player.getInventory().setChanged();
        }
    }

    private static boolean initialize(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof IGun gun)) {
            return false;
        }
        if (stack.getOrCreateTag().getBoolean(INITIALIZED_TAG)) {
            return false;
        }
        CommonGunIndex index = TimelessAPI.getCommonGunIndex(gun.getGunId(stack)).orElse(null);
        if (index == null || index.getGunData() == null) {
            return false;
        }

        int magazineSize = Math.max(0, index.getGunData().getAmmoAmount());
        gun.setCurrentAmmoCount(stack, magazineSize);
        gun.setDummyAmmoAmount(stack, magazineSize * maxReserveMagazines);
        gun.setMaxDummyAmmoAmount(stack, magazineSize * maxReserveMagazines);
        stack.getOrCreateTag().putBoolean(INITIALIZED_TAG, true);
        return true;
    }
}
