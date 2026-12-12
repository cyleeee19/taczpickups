package com.cylee.taczpickups.item;

import com.cylee.taczpickups.AmmoPickupHandler;
import com.cylee.taczpickups.GunAmmoInitializer;
import com.cylee.taczpickups.TaczPickups;
import com.cylee.taczpickups.TaczPickupsAttributes;
import com.cylee.taczpickups.TaczPickupsEffects;
import com.cylee.taczpickups.client.AmmoBoxClientSetup;
import com.cylee.taczpickups.config.AmmoBoxDefinition;
import com.cylee.taczpickups.config.AmmoBoxRegistry;
import com.cylee.taczpickups.network.TaczPickupsNetwork;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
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
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AmmoBoxItem extends Item {
    public static final String TAG_BOX_ID = "BoxId";
    private static final String TAG_RECHARGING = "TaczPickupsBoxRecharging";
    private static final String TAG_READY_TIME = "TaczPickupsBoxReadyTime";
    private static final String TAG_TIME_READY = "TaczPickupsBoxTimeReady";
    private static final String TAG_MELEE_READY = "TaczPickupsBoxMeleeReady";
    private static final Pattern PLACEHOLDER_PATTERN = Pattern.compile(
            "\\{(duration|duration_int|effect|effect_int)(?::(-?\\d+(?:\\.\\d+)?))?\\}"
    );

    public AmmoBoxItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static ItemStack createStack(String boxId) {
        ItemStack stack = new ItemStack(TaczPickups.AMMO_BOX.get());
        setBoxId(stack, boxId);
        return stack;
    }

    public static void setBoxId(ItemStack stack, String boxId) {
        stack.getOrCreateTag().putString(TAG_BOX_ID, boxId.toLowerCase(Locale.ROOT));
    }

    public static String getBoxId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG_BOX_ID, Tag.TAG_STRING)) {
            String id = tag.getString(TAG_BOX_ID);
            if (!id.isBlank()) {
                return id.toLowerCase(Locale.ROOT);
            }
        }
        return AmmoBoxRegistry.getDefaultId();
    }

    public static AmmoBoxDefinition getDefinition(ItemStack stack) {
        return AmmoBoxRegistry.getClientOrFallback(getBoxId(stack));
    }

    public static AmmoBoxDefinition getServerDefinition(ItemStack stack) {
        return AmmoBoxRegistry.getServerOrFallback(getBoxId(stack));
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

    public static void startRecharging(ItemStack stack, long currentGameTime, int cooldownTicks, boolean requireMelee) {
        CompoundTag tag = stack.getOrCreateTag();
        if (cooldownTicks <= 0 && !requireMelee) {
            clearRecharging(stack);
            return;
        }
        tag.putBoolean(TAG_RECHARGING, true);
        tag.putLong(TAG_READY_TIME, currentGameTime + Math.max(0, cooldownTicks));
        tag.putBoolean(TAG_TIME_READY, cooldownTicks <= 0);
        tag.putBoolean(TAG_MELEE_READY, !requireMelee);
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

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isRecharging(stack)) {
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            AmmoBoxDefinition def = getServerDefinition(stack);
            int totalGranted = refillHotbarGuns(serverPlayer, def);
            AmmoPickupHandler.playPickupSounds(serverPlayer);
            if (totalGranted > 0) {
                TaczPickupsNetwork.sendAmmoPickupNotify(serverPlayer, totalGranted);
            }
            double buffDurationMult = TaczPickupsAttributes.getAmmoBoxBuffDurationMultiplier(serverPlayer);
            double buffEffectMult = TaczPickupsAttributes.getAmmoBoxBuffEffectMultiplier(serverPlayer);
            executeCommands(serverPlayer, def, buffDurationMult, buffEffectMult);
            applyBuffIndicator(serverPlayer, def.buffDurationSeconds(), buffDurationMult);
            disableAllAmmoBoxes(serverPlayer, level.getGameTime(), def.cooldownTicks());
            serverPlayer.getInventory().setChanged();
        }

        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private int refillHotbarGuns(ServerPlayer player, AmmoBoxDefinition def) {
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
            int refillAmount = (int) Math.ceil(mag * def.refillMagazines());
            int grant = Math.min(refillAmount, Math.max(0, max - gun.getDummyAmmoAmount(gunStack)));
            if (grant > 0) {
                gun.addDummyAmmoAmount(gunStack, grant);
                totalGranted += grant;
            }
        }
        return totalGranted;
    }

    private static void executeCommands(
            ServerPlayer player,
            AmmoBoxDefinition def,
            double buffDurationMult,
            double buffEffectMult
    ) {
        List<String> commands = def.commands();
        if (commands.isEmpty() || player.getServer() == null) {
            return;
        }
        CommandSourceStack source = player.createCommandSourceStack()
                .withPermission(2)
                .withSuppressedOutput();
        Commands dispatcher = player.getServer().getCommands();
        String playerName = player.getGameProfile().getName();
        for (String rawCommand : commands) {
            if (rawCommand == null || rawCommand.isBlank()) {
                continue;
            }
            String command = rawCommand.trim();
            if (command.startsWith("/")) {
                command = command.substring(1);
            }
            command = command.replace("{player}", playerName);
            command = expandPlaceholders(command, def.buffDurationSeconds(), buffDurationMult, buffEffectMult, false);
            dispatcher.performPrefixedCommand(source, command);
        }
    }

    private static void applyBuffIndicator(ServerPlayer player, float buffDurationSeconds, double buffDurationMult) {
        if (buffDurationSeconds <= 0.0F || buffDurationMult <= 0.0D) {
            return;
        }
        int buffTicks = Math.round((float) (buffDurationSeconds * buffDurationMult * 20.0D));
        if (buffTicks > 0) {
            player.addEffect(new MobEffectInstance(
                    TaczPickupsEffects.AMMO_BOX_BUFF.get(),
                    buffTicks,
                    0,
                    false,
                    false,
                    true
            ));
        }
    }

    private static void disableAllAmmoBoxes(ServerPlayer player, long gameTime, int usedCooldownTicks) {
        disableBoxesInList(player.getInventory().items, gameTime);
        disableBoxesInList(player.getInventory().offhand, gameTime);
        disableBoxesInList(player.getInventory().armor, gameTime);
        if (usedCooldownTicks > 0) {
            player.getCooldowns().addCooldown(TaczPickups.AMMO_BOX.get(), usedCooldownTicks);
            player.addEffect(new MobEffectInstance(
                    TaczPickupsEffects.AMMO_BOX_COOLDOWN.get(),
                    usedCooldownTicks,
                    0,
                    false,
                    false,
                    true
            ));
        }
    }

    private static void disableBoxesInList(List<ItemStack> stacks, long gameTime) {
        for (ItemStack invStack : stacks) {
            if (!invStack.isEmpty() && invStack.getItem() instanceof AmmoBoxItem) {
                AmmoBoxDefinition def = getServerDefinition(invStack);
                startRecharging(invStack, gameTime, def.cooldownTicks(), def.requiredMeleeDamage() > 0.0F);
            }
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        AmmoBoxDefinition def = getDefinition(stack);
        MutableComponent name = Component.literal(def.displayName());
        if (def.nameColor() != null) {
            name.withStyle(Style.EMPTY.withColor(def.nameColor()));
        }
        return name;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return getDefinition(stack).glint() || super.isFoil(stack);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        AmmoBoxDefinition def = getDefinition(stack);
        String magazines = formatNumber(def.refillMagazines());
        Integer clientRefills = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> AmmoBoxClientSetup.getClientAmmoBoxGunRefills());
        int maxGunsRefilled = clientRefills != null ? clientRefills : TaczPickupsAttributes.DEFAULT_AMMO_BOX_GUN_REFILLS;
        Double clientDurationMult = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> AmmoBoxClientSetup.getClientAmmoBoxBuffDurationMultiplier());
        double buffDurationMult = clientDurationMult != null ? clientDurationMult : TaczPickupsAttributes.DEFAULT_AMMO_BOX_BUFF_DURATION_MULTIPLIER;
        Double clientEffectMult = DistExecutor.unsafeCallWhenOn(Dist.CLIENT, () -> () -> AmmoBoxClientSetup.getClientAmmoBoxBuffEffectMultiplier());
        double buffEffectMult = clientEffectMult != null ? clientEffectMult : TaczPickupsAttributes.DEFAULT_AMMO_BOX_BUFF_EFFECT_MULTIPLIER;

        tooltip.add(Component.translatable(
                "tooltip.taczpickups.ammo_box.refill",
                magazines, maxGunsRefilled
        ).withStyle(ChatFormatting.GRAY));

        for (String extra : def.extraTooltips()) {
            String formattedExtra = expandPlaceholders(extra, def.buffDurationSeconds(), buffDurationMult, buffEffectMult, true);
            tooltip.add(Component.literal(formattedExtra).withStyle(ChatFormatting.GRAY));
        }

        boolean waitingForCooldown = isRecharging(stack) && !isTimeReady(stack);
        boolean waitingForMelee = isRecharging(stack) && !isMeleeReady(stack);

        if (def.cooldownTicks() > 0) {
            String cooldownSeconds = formatNumber(def.cooldownTicks() / 20.0F);
            tooltip.add(Component.translatable("tooltip.taczpickups.ammo_box.cooldown", cooldownSeconds)
                    .withStyle(waitingForCooldown ? ChatFormatting.GOLD : ChatFormatting.WHITE));
        }

        if (def.requiredMeleeDamage() > 0.0F) {
            String dmg = formatNumber(def.requiredMeleeDamage());
            tooltip.add(Component.translatable("tooltip.taczpickups.ammo_box.melee_required", dmg)
                    .withStyle(waitingForMelee ? ChatFormatting.GOLD : ChatFormatting.WHITE));
        }
    }

    private static String expandPlaceholders(
            String template,
            double baseDurationSeconds,
            double durationMult,
            double effectMult,
            boolean forTooltip
    ) {
        if (template.indexOf('{') < 0) {
            return template;
        }
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(template);
        StringBuilder sb = new StringBuilder(template.length());
        while (matcher.find()) {
            String key = matcher.group(1);
            String numGroup = matcher.group(2);
            String replacement;
            switch (key) {
                case "duration" -> {
                    double base = numGroup != null ? Double.parseDouble(numGroup) : baseDurationSeconds;
                    replacement = formatScaled(base * durationMult, forTooltip ? 2 : 4);
                }
                case "duration_int" -> {
                    double base = numGroup != null ? Double.parseDouble(numGroup) : baseDurationSeconds;
                    replacement = Long.toString(Math.round(base * durationMult));
                }
                case "effect" -> {
                    if (numGroup == null) {
                        replacement = matcher.group(0);
                    } else {
                        replacement = formatScaled(Double.parseDouble(numGroup) * effectMult, forTooltip ? 2 : 4);
                    }
                }
                case "effect_int" -> {
                    if (numGroup == null) {
                        replacement = matcher.group(0);
                    } else {
                        replacement = Long.toString(Math.round(Double.parseDouble(numGroup) * effectMult));
                    }
                }
                default -> replacement = matcher.group(0);
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static String formatScaled(double value, int maxDecimals) {
        String formatted = String.format(Locale.ROOT, "%." + maxDecimals + "f", value);
        int dot = formatted.indexOf('.');
        if (dot >= 0) {
            int end = formatted.length();
            while (end > dot + 1 && formatted.charAt(end - 1) == '0') {
                end--;
            }
            if (end == dot + 1) {
                end = dot;
            }
            formatted = formatted.substring(0, end);
        }
        return formatted.equals("-0") ? "0" : formatted;
    }

    private static String formatNumber(float value) {
        return formatScaled(value, 2);
    }
}
