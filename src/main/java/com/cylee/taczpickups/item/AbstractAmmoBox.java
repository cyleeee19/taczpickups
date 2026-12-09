package com.cylee.taczpickups.item;

import com.cylee.taczpickups.AmmoPickupHandler;
import com.cylee.taczpickups.GunAmmoInitializer;
import com.cylee.taczpickups.TaczPickupsAttributes;
import com.cylee.taczpickups.client.AmmoBoxClientSetup;
import com.cylee.taczpickups.network.TaczPickupsNetwork;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public abstract class AbstractAmmoBox extends Item {
    private static final String TAG_RECHARGING = "TaczPickupsBoxRecharging";
    private static final String TAG_READY_TIME = "TaczPickupsBoxReadyTime";
    private static final String TAG_TIME_READY = "TaczPickupsBoxTimeReady";
    private static final String TAG_MELEE_READY = "TaczPickupsBoxMeleeReady";

    public static final int DEFAULT_TINT_COLOR = 0x727D6B;

    private final float refillMagazines;
    private final int cooldownTicks;
    private final float requiredMeleeDamage;

    protected AbstractAmmoBox(Properties properties, float refillMagazines, int cooldownTicks, float requiredMeleeDamage) {
        super(properties.stacksTo(1));
        this.refillMagazines = refillMagazines;
        this.cooldownTicks = cooldownTicks;
        this.requiredMeleeDamage = requiredMeleeDamage;
    }

    public int getTintColor() {
        return DEFAULT_TINT_COLOR;
    }

    public float getRefillMagazines() {
        return refillMagazines;
    }

    public int getCooldownTicks() {
        return cooldownTicks;
    }

    public float getRequiredMeleeDamage() {
        return requiredMeleeDamage;
    }

    public static boolean isRecharging(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_RECHARGING);
    }

    public static boolean isTimeReady(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_TIME_READY);
    }

    public static boolean isMeleeReady(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_MELEE_READY);
    }

    public static long getReadyGameTime(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null ? tag.getLong(TAG_READY_TIME) : 0L;
    }

    public static void startRecharging(ItemStack stack, long currentGameTime, int cooldownTicks) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(TAG_RECHARGING, true);
        tag.putLong(TAG_READY_TIME, currentGameTime + cooldownTicks);
        tag.putBoolean(TAG_TIME_READY, cooldownTicks <= 0);
        tag.putBoolean(TAG_MELEE_READY, false);
    }

    public static boolean markTimeReady(ItemStack stack) {
        if (!isRecharging(stack) || isTimeReady(stack)) {
            return false;
        }
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(TAG_TIME_READY, true);
        if (tag.getBoolean(TAG_MELEE_READY)) {
            clearRecharging(stack);
        }
        return true;
    }

    public static boolean markMeleeReady(ItemStack stack) {
        if (!isRecharging(stack) || isMeleeReady(stack)) {
            return false;
        }
        CompoundTag tag = stack.getOrCreateTag();
        tag.putBoolean(TAG_MELEE_READY, true);
        if (tag.getBoolean(TAG_TIME_READY)) {
            clearRecharging(stack);
        }
        return true;
    }

    private static void clearRecharging(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return;
        }
        tag.remove(TAG_RECHARGING);
        tag.remove(TAG_READY_TIME);
        tag.remove(TAG_TIME_READY);
        tag.remove(TAG_MELEE_READY);
    }

    @Nullable
    protected MobEffectInstance createExtraEffect() {
        return null;
    }

    protected void applyExtraEffects(ServerPlayer player, ItemStack stack) {
        MobEffectInstance effect = createExtraEffect();
        if (effect != null) {
            player.addEffect(effect);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isRecharging(stack)) {
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            int totalGranted = refillHotbarGuns(serverPlayer);
            AmmoPickupHandler.playPickupSounds(serverPlayer);
            if (totalGranted > 0) {
                TaczPickupsNetwork.sendAmmoPickupNotify(serverPlayer, totalGranted);
            }
            applyExtraEffects(serverPlayer, stack);
            disableAllAmmoBoxes(serverPlayer, level.getGameTime());
            serverPlayer.getInventory().setChanged();
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private int refillHotbarGuns(ServerPlayer player) {
        int totalGranted = 0;
        int gunsFound = 0;
        int maxGunsRefilled = TaczPickupsAttributes.getAmmoBoxGunRefills(player);
        List<ItemStack> items = player.getInventory().items;
        int hotbarSize = Math.min(Inventory.getSelectionSize(), items.size());
        for (int slot = 0; slot < hotbarSize && gunsFound < maxGunsRefilled; slot++) {
            ItemStack gunStack = items.get(slot);
            if (gunStack.isEmpty() || !(gunStack.getItem() instanceof IGun gun)) {
                continue;
            }
            var index = TimelessAPI.getCommonGunIndex(gun.getGunId(gunStack)).orElse(null);
            if (index == null || index.getGunData() == null) {
                continue;
            }
            gunsFound++;
            int mag = Math.max(0, index.getGunData().getAmmoAmount());
            int max = mag * GunAmmoInitializer.getMaxReserveMagazines(index);
            gun.setMaxDummyAmmoAmount(gunStack, max);
            int refillAmount = (int) Math.ceil(mag * getRefillMagazines());
            int grant = Math.min(refillAmount, Math.max(0, max - gun.getDummyAmmoAmount(gunStack)));
            if (grant > 0) {
                gun.addDummyAmmoAmount(gunStack, grant);
                totalGranted += grant;
            }
        }
        return totalGranted;
    }

    private static void disableAllAmmoBoxes(ServerPlayer player, long gameTime) {
        Set<AbstractAmmoBox> seenTypes = new HashSet<>();
        disableBoxesInList(player.getInventory().items, gameTime, seenTypes);
        disableBoxesInList(player.getInventory().offhand, gameTime, seenTypes);
        disableBoxesInList(player.getInventory().armor, gameTime, seenTypes);
        for (AbstractAmmoBox boxType : seenTypes) {
            player.getCooldowns().addCooldown(boxType, boxType.getCooldownTicks());
        }
    }

    private static void disableBoxesInList(List<ItemStack> stacks, long gameTime, Set<AbstractAmmoBox> seenTypes) {
        for (ItemStack invStack : stacks) {
            if (!invStack.isEmpty() && invStack.getItem() instanceof AbstractAmmoBox box) {
                startRecharging(invStack, gameTime, box.getCooldownTicks());
                seenTypes.add(box);
            }
        }
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String magazines = formatNumber(refillMagazines);
        Integer clientRefills = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> AmmoBoxClientSetup.getClientAmmoBoxGunRefills());
        int maxGunsRefilled = clientRefills != null ? clientRefills : TaczPickupsAttributes.DEFAULT_AMMO_BOX_GUN_REFILLS;
        MobEffectInstance extraEffect = createExtraEffect();
        if (extraEffect != null) {
            Component effectName = Component.literal(
                    extraEffect.getEffect().getDisplayName().getString() + " " + toRoman(extraEffect.getAmplifier() + 1)
            );
            String effectSeconds = formatNumber(extraEffect.getDuration() / 20.0F);
            tooltip.add(Component.translatable(
                    "tooltip.taczpickups.ammo_box.refill_with_effect",
                    magazines, maxGunsRefilled, effectName, effectSeconds
            ).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.translatable(
                    "tooltip.taczpickups.ammo_box.refill",
                    magazines, maxGunsRefilled
            ).withStyle(ChatFormatting.GRAY));
        }

        boolean waitingForCooldown = isRecharging(stack) && !isTimeReady(stack);
        boolean waitingForMelee = isRecharging(stack) && !isMeleeReady(stack);

        String cooldownSeconds = formatNumber(cooldownTicks / 20.0F);
        tooltip.add(Component.translatable("tooltip.taczpickups.ammo_box.cooldown", cooldownSeconds)
                .withStyle(waitingForCooldown ? ChatFormatting.GOLD : ChatFormatting.WHITE));

        String dmg = formatNumber(requiredMeleeDamage);
        tooltip.add(Component.translatable("tooltip.taczpickups.ammo_box.melee_required", dmg)
                .withStyle(waitingForMelee ? ChatFormatting.GOLD : ChatFormatting.WHITE));
    }

    private static String formatNumber(float value) {
        if (value == (int) value) {
            return Integer.toString((int) value);
        }
        String formatted = String.format(Locale.ROOT, "%.2f", value);
        if (formatted.endsWith("0")) {
            formatted = formatted.substring(0, formatted.length() - 1);
        }
        return formatted;
    }

    private static String toRoman(int number) {
        return switch (number) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> Integer.toString(number);
        };
    }
}
