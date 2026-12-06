package com.cylee.taczpickups;

import com.cylee.taczpickups.item.AbstractAmmoBox;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = TaczPickups.MODID)
public final class AmmoBoxHandler {
    private AmmoBoxHandler() {}

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof AbstractAmmoBox) || !AbstractAmmoBox.isRecharging(stack)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
        if (!event.getLevel().isClientSide()) {
            Player player = event.getEntity();
            var random = event.getLevel().getRandom();
            event.getLevel().playSound(
                    null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.SHIELD_BLOCK,
                    SoundSource.PLAYERS,
                    1.0F,
                    0.8F + random.nextFloat() * 0.4F
            );
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) {
            return;
        }
        Player player = event.player;
        long gameTime = player.level().getGameTime();
        boolean anyCompleted = false;
        anyCompleted |= tickBoxList(player.getInventory().items, gameTime);
        anyCompleted |= tickBoxList(player.getInventory().offhand, gameTime);
        anyCompleted |= tickBoxList(player.getInventory().armor, gameTime);

        if (anyCompleted) {
            player.getInventory().setChanged();
            player.level().playSound(
                    null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.RESPAWN_ANCHOR_CHARGE,
                    SoundSource.PLAYERS,
                    0.7F,
                    1.0F
            );
        }
    }

    private static boolean tickBoxList(List<ItemStack> stacks, long gameTime) {
        boolean anyCompleted = false;
        for (ItemStack stack : stacks) {
            if (stack.isEmpty() || !(stack.getItem() instanceof AbstractAmmoBox)) {
                continue;
            }
            if (AbstractAmmoBox.isRecharging(stack)
                    && !AbstractAmmoBox.isTimeReady(stack)
                    && gameTime >= AbstractAmmoBox.getReadyGameTime(stack)) {
                anyCompleted |= AbstractAmmoBox.markTimeReady(stack);
            }
        }
        return anyCompleted;
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        DamageSource source = event.getSource();
        if (!source.is(DamageTypes.PLAYER_ATTACK)
                || source.getDirectEntity() != source.getEntity()
                || !(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        float damage = event.getAmount();
        boolean anySatisfied = false;
        anySatisfied |= applyMeleeHitToBoxes(player.getInventory().items, damage);
        anySatisfied |= applyMeleeHitToBoxes(player.getInventory().offhand, damage);
        anySatisfied |= applyMeleeHitToBoxes(player.getInventory().armor, damage);

        if (anySatisfied) {
            player.getInventory().setChanged();
            player.level().playSound(
                    null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TRIDENT_RETURN,
                    SoundSource.PLAYERS,
                    1.2F,
                    1.0F
            );
        }
    }

    private static boolean applyMeleeHitToBoxes(List<ItemStack> stacks, float damage) {
        boolean anySatisfied = false;
        for (ItemStack stack : stacks) {
            if (stack.isEmpty() || !(stack.getItem() instanceof AbstractAmmoBox box)) {
                continue;
            }
            if (AbstractAmmoBox.isRecharging(stack)
                    && !AbstractAmmoBox.isMeleeReady(stack)
                    && damage >= box.getRequiredMeleeDamage()) {
                anySatisfied |= AbstractAmmoBox.markMeleeReady(stack);
            }
        }
        return anySatisfied;
    }
}
