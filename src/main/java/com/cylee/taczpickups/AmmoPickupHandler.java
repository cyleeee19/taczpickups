package com.cylee.taczpickups;

import com.cylee.taczpickups.item.AmmoPickupItem;
import com.cylee.taczpickups.network.TaczPickupsNetwork;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = TaczPickups.MODID)
public final class AmmoPickupHandler {
    private AmmoPickupHandler() {}

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !(entity instanceof Mob)) {
            return;
        }
        double dropChance = TaczPickupsAttributes.DEFAULT_AMMO_PICKUP_DROP_CHANCE;
        if (event.getSource().getEntity() instanceof Player killer) {
            dropChance = TaczPickupsAttributes.getAmmoPickupDropChance(killer);
        }
        if (dropChance <= 0.0D) {
            return;
        }
        RandomSource random = entity.level().getRandom();
        int count = (int) Math.floor(dropChance);
        if (random.nextDouble() < (dropChance - count)) {
            count++;
        }
        for (int i = 0; i < count; i++) {
            ItemStack stack = new ItemStack(TaczPickups.AMMO_PICKUP.get());
            AmmoPickupItem.assignRandomDisplayAmmo(stack, random);
            ItemEntity drop = new ItemEntity(
                    entity.level(),
                    entity.getX(),
                    entity.getY() + 0.25D,
                    entity.getZ(),
                    stack
            );
            drop.setDefaultPickUpDelay();
            event.getDrops().add(drop);
        }
    }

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
        if (!entity.getItem().is(TaczPickups.AMMO_PICKUP.get())) return;
        event.setCanceled(true);
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        if (TaczPickupsAttributes.getPickupRadius(player) <= 0.0D) return;
        tryConsumePickup(player, entity, false);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        Player player = event.player;
        if (!player.isAlive() || player.isSpectator()) return;
        double radius = TaczPickupsAttributes.getPickupRadius(player);
        if (radius <= TaczPickupsAttributes.DEFAULT_PICKUP_RADIUS) return;
        if (!(player.getMainHandItem().getItem() instanceof IGun)) return;

        AABB box = player.getBoundingBox().inflate(radius);
        double maxDistSqr = radius * radius;
        List<ItemEntity> nearby = player.level().getEntitiesOfClass(
                ItemEntity.class,
                box,
                item -> item.isAlive()
                        && !item.hasPickUpDelay()
                        && item.getItem().is(TaczPickups.AMMO_PICKUP.get())
        );
        for (ItemEntity entity : nearby) {
            if (entity.distanceToSqr(player) > maxDistSqr) continue;
            if (!tryConsumePickup(player, entity, true)) {
                break;
            }
        }
    }

    private static boolean tryConsumePickup(Player player, ItemEntity entity, boolean playTakeAnimation) {
        ItemStack dropped = entity.getItem();
        if (dropped.isEmpty() || !dropped.is(TaczPickups.AMMO_PICKUP.get())) return false;
        if (!(player.getMainHandItem().getItem() instanceof IGun gun)) return false;

        ItemStack stack = player.getMainHandItem();
        var index = TimelessAPI.getCommonGunIndex(gun.getGunId(stack)).orElse(null);
        if (index == null || index.getGunData() == null) return false;

        int mag = Math.max(0, index.getGunData().getAmmoAmount());
        int max = mag * GunAmmoInitializer.getMaxReserveMagazines(index);
        gun.setMaxDummyAmmoAmount(stack, max);

        double refillMagazines = TaczPickupsAttributes.getPickupRefillMagazines(player);
        int refillAmount = (int) Math.ceil(mag * refillMagazines);
        int grant = Math.min(refillAmount, Math.max(0, max - gun.getDummyAmmoAmount(stack)));
        if (grant <= 0) return false;

        gun.addDummyAmmoAmount(stack, grant);
        if (playTakeAnimation) {
            player.take(entity, 1);
        }
        dropped.shrink(1);
        if (dropped.isEmpty()) entity.discard();
        player.getInventory().setChanged();

        playPickupSounds(player);
        if (player instanceof ServerPlayer serverPlayer) {
            TaczPickupsNetwork.sendAmmoPickupNotify(serverPlayer, grant);
        }
        return true;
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
