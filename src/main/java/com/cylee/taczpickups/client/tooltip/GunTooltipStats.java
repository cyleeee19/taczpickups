package com.cylee.taczpickups.client.tooltip;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.config.sync.SyncConfig;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.modifier.custom.InaccuracyModifier;
import com.tacz.guns.resource.modifier.custom.PierceModifier;
import com.tacz.guns.resource.modifier.custom.RpmModifier;
import com.tacz.guns.resource.pojo.data.attachment.Modifier;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import com.tacz.guns.resource.pojo.data.gun.BurstData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.resource.pojo.data.gun.GunFireModeAdjustData;
import com.tacz.guns.resource.pojo.data.gun.InaccuracyType;
import com.tacz.guns.util.AttachmentDataUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Computes formatted stat lines for the custom gun tooltip.
 */
public final class GunTooltipStats {
    private static final DecimalFormat DEC_FORMAT = new DecimalFormat("0.##");
    private static final DecimalFormat PERCENT_FORMAT = new DecimalFormat("0.##%");

    private GunTooltipStats() {
    }

    public record ShiftDetails(
            MutableComponent pierce,
            MutableComponent armorPierce,
            MutableComponent headshotMultiplier,
            MutableComponent burstDps,
            MutableComponent sustainedDps,
            MutableComponent damagePerMag
    ) {
    }

    public static MutableComponent buildFireModesLine(ItemStack gun, IGun iGun, CommonGunIndex gunIndex) {
        GunData gunData = gunIndex.getGunData();
        List<FireMode> fireModes = gunData.getFireModeSet();
        List<Modifier> rpmModifiers = collectRpmModifiers(gun, gunData);
        double boltTimeSec = GunLuaTimingSimulator.getBoltTimeSeconds(gun, iGun, gunIndex);

        MutableComponent value = Component.empty();
        boolean first = true;
        for (FireMode mode : fireModes) {
            if (mode == FireMode.UNKNOWN && fireModes.size() > 1) {
                continue;
            }
            if (!first) {
                value.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            }
            first = false;

            MutableComponent modeName = getFireModeName(mode);
            value.append(modeName.withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" (").withStyle(ChatFormatting.GRAY));
            if (mode == FireMode.BURST) {
                BurstData burst = gunData.getBurstData();
                int intraBpm = (burst != null && burst.getBpm() > 0) ? burst.getBpm() : 300;
                int count = (burst != null && burst.getCount() > 0) ? burst.getCount() : 1;
                double minInterval = (burst != null && burst.getMinInterval() > 0)
                        ? burst.getMinInterval()
                        : (count * 60.0 / intraBpm);
                double cycleSec = Math.max(minInterval, count * 60.0 / intraBpm) + boltTimeSec;
                int sustainedRpm = Math.max(1, (int) Math.round((count * 60.0) / cycleSec));
                value.append(Component.literal(Integer.toString(sustainedRpm)).withStyle(ChatFormatting.GOLD))
                        .append(Component.literal(" / ").withStyle(ChatFormatting.GRAY))
                        .append(Component.literal(Integer.toString(intraBpm)).withStyle(ChatFormatting.GOLD));
            } else {
                int baseRpm = gunData.getRoundsPerMinute(mode);
                int modRpm = Mth.clamp((int) Math.round(AttachmentPropertyManager.eval(rpmModifiers, baseRpm)), 1, 1200);
                double cycleSec = (60.0 / modRpm) + boltTimeSec;
                int effectiveRpm = Math.max(1, (int) Math.round(60.0 / cycleSec));
                value.append(Component.literal(Integer.toString(effectiveRpm)).withStyle(ChatFormatting.GOLD));
            }
            value.append(Component.literal(")").withStyle(ChatFormatting.GRAY));
        }

        return Component.translatable("tooltip.taczpickups.gun.firemode_rpm").append(value);
    }

    public static MutableComponent buildMagazineSizeLine(ItemStack gun, IGun iGun, CommonGunIndex gunIndex) {
        GunData gunData = gunIndex.getGunData();
        MutableComponent value;
        if (iGun.useInventoryAmmo(gun)) {
            value = Component.translatable("tooltip.tacz.gun.inventory_mode").withStyle(ChatFormatting.YELLOW);
        } else {
            int barrelBullet = (iGun.hasBulletInBarrel(gun) && gunData.getBolt() != Bolt.OPEN_BOLT) ? 1 : 0;
            int current = iGun.getCurrentAmmoCount(gun) + barrelBullet;
            int capacity = AttachmentDataUtils.getAmmoCountWithAttachment(gun, gunData);
            ChatFormatting currentColor;
            if (current <= 0) {
                currentColor = ChatFormatting.RED;
            } else if (current >= capacity) {
                currentColor = ChatFormatting.GREEN;
            } else {
                currentColor = ChatFormatting.YELLOW;
            }
            value = Component.literal(Integer.toString(current)).withStyle(currentColor)
                    .append(Component.literal("/" + capacity).withStyle(ChatFormatting.GRAY));
        }
        return Component.translatable("tooltip.taczpickups.gun.magazine_size").append(value);
    }

    public static MutableComponent buildReloadSpeedLine(ItemStack gun, IGun iGun, CommonGunIndex gunIndex) {
        GunLuaTimingSimulator.ReloadTiming timing = GunLuaTimingSimulator.getReloadTiming(gun, iGun, gunIndex);
        String emptyStr = formatSeconds(timing.emptySeconds());
        String tacStr = formatSeconds(timing.tacticalSeconds());

        MutableComponent line = Component.translatable("tooltip.taczpickups.gun.reload_speed")
                .append(Component.literal(emptyStr).withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(" (").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(tacStr).withStyle(ChatFormatting.AQUA))
                .append(Component.literal(")").withStyle(ChatFormatting.GRAY));
        if (timing.shellByShell() && timing.perShellSeconds() > 0.0) {
            line.append(Component.literal(" [" + formatSeconds(timing.perShellSeconds()) + "/shell]")
                    .withStyle(ChatFormatting.DARK_AQUA));
        }
        return line;
    }

    public static MutableComponent buildInaccuracyLine(ItemStack gun, IGun iGun, CommonGunIndex gunIndex) {
        GunData gunData = gunIndex.getGunData();
        float stand = computeInaccuracy(gun, iGun, gunData, InaccuracyType.STAND);
        float aim = computeInaccuracy(gun, iGun, gunData, InaccuracyType.AIM);

        return Component.translatable("tooltip.taczpickups.gun.standing_inaccuracy")
                .append(Component.literal(DEC_FORMAT.format(stand)).withStyle(ChatFormatting.WHITE))
                .append(Component.literal(", ").withStyle(ChatFormatting.GRAY))
                .append(Component.translatable("tooltip.taczpickups.gun.aiming_inaccuracy"))
                .append(Component.literal(DEC_FORMAT.format(aim)).withStyle(ChatFormatting.AQUA));
    }

    public static MutableComponent buildDrawPutAwayLine(CommonGunIndex gunIndex) {
        GunData gunData = gunIndex.getGunData();
        String drawStr = formatSeconds(gunData.getDrawTime());
        String putAwayStr = formatSeconds(gunData.getPutAwayTime());

        return Component.translatable("tooltip.taczpickups.gun.draw_time")
                .append(Component.literal(drawStr).withStyle(ChatFormatting.WHITE))
                .append(Component.literal(", ").withStyle(ChatFormatting.GRAY))
                .append(Component.translatable("tooltip.taczpickups.gun.put_away_time"))
                .append(Component.literal(putAwayStr).withStyle(ChatFormatting.WHITE));
    }

    @Nullable
    public static MutableComponent buildMaxHeatLine(CommonGunIndex gunIndex) {
        GunData gunData = gunIndex.getGunData();
        if (!gunData.hasHeatData() || gunData.getHeatData() == null) {
            return null;
        }
        float maxHeat = gunData.getHeatData().getHeatMax();
        return Component.translatable("tooltip.taczpickups.gun.max_heat")
                .append(Component.literal(DEC_FORMAT.format(maxHeat)).withStyle(ChatFormatting.RED));
    }

    public static ShiftDetails buildShiftDetails(ItemStack gun, IGun iGun, CommonGunIndex gunIndex) {
        GunData gunData = gunIndex.getGunData();
        BulletData bulletData = gunData.getBulletData();

        // Pierce
        List<Modifier> pierceModifiers = collectSimpleModifiers(gun, gunData, PierceModifier.ID);
        int pierce = Math.max(1, (int) Math.round(AttachmentPropertyManager.eval(pierceModifiers, bulletData.getPierce())));
        MutableComponent pierceLine = Component.translatable("tooltip.taczpickups.gun.pierce")
                .append(Component.literal(Integer.toString(pierce)).withStyle(ChatFormatting.WHITE));

        // Armor pierce & headshot multiplier
        double armorIgnore = bulletData.getExtraDamage() != null
                ? Mth.clamp(AttachmentDataUtils.getArmorIgnoreWithAttachment(gun, gunData), 0.0, 1.0)
                : 0.0;
        double headshot = bulletData.getExtraDamage() != null
                ? AttachmentDataUtils.getHeadshotMultiplier(gun, gunData)
                : 1.0;
        MutableComponent armorPierceLine = Component.translatable("tooltip.taczpickups.gun.armor_pierce")
                .append(Component.literal(PERCENT_FORMAT.format(armorIgnore)).withStyle(ChatFormatting.GOLD));
        MutableComponent headshotLine = Component.translatable("tooltip.taczpickups.gun.headshot_multiplier")
                .append(Component.literal("x" + DEC_FORMAT.format(headshot)).withStyle(ChatFormatting.GOLD));

        // Per-shot damage & effective RPM for active fire mode
        double shotDamage = computeShotDamage(gun, gunData);
        FireMode activeMode = resolveActiveFireMode(gun, iGun, gunData);
        List<Modifier> rpmModifiers = collectRpmModifiers(gun, gunData);
        double boltTimeSec = GunLuaTimingSimulator.getBoltTimeSeconds(gun, iGun, gunIndex);
        double effectiveRpm = computeEffectiveRpm(gunData, activeMode, rpmModifiers, boltTimeSec);

        double burstDps = shotDamage * (effectiveRpm / 60.0);
        MutableComponent burstDpsLine = Component.translatable("tooltip.taczpickups.gun.burst_dps")
                .append(Component.literal(DEC_FORMAT.format(burstDps)).withStyle(ChatFormatting.GOLD));

        MutableComponent sustainedDpsLine;
        MutableComponent dmgPerMagLine;
        if (iGun.useInventoryAmmo(gun)) {
            sustainedDpsLine = Component.translatable("tooltip.taczpickups.gun.sustained_dps")
                    .append(Component.literal(DEC_FORMAT.format(burstDps)).withStyle(ChatFormatting.YELLOW));
            dmgPerMagLine = Component.translatable("tooltip.taczpickups.gun.dmg_per_mag")
                    .append(Component.literal("N/A").withStyle(ChatFormatting.GRAY));
        } else {
            int capacity = Math.max(1, AttachmentDataUtils.getAmmoCountWithAttachment(gun, gunData));
            double cycleSec = 60.0 / Math.max(1.0, effectiveRpm);
            double emptyReloadSec = GunLuaTimingSimulator.getReloadTiming(gun, iGun, gunIndex).emptySeconds();
            double magDamage = shotDamage * capacity;
            double sustainedDps = magDamage / (capacity * cycleSec + emptyReloadSec);

            sustainedDpsLine = Component.translatable("tooltip.taczpickups.gun.sustained_dps")
                    .append(Component.literal(DEC_FORMAT.format(sustainedDps)).withStyle(ChatFormatting.YELLOW));
            dmgPerMagLine = Component.translatable("tooltip.taczpickups.gun.dmg_per_mag")
                    .append(Component.literal(DEC_FORMAT.format(magDamage)).withStyle(ChatFormatting.GOLD));
        }

        return new ShiftDetails(pierceLine, armorPierceLine, headshotLine, burstDpsLine, sustainedDpsLine, dmgPerMagLine);
    }

    private static double computeShotDamage(ItemStack gun, GunData gunData) {
        double damage = AttachmentDataUtils.getDamageWithAttachment(gun, gunData);
        BulletData bulletData = gunData.getBulletData();
        if (bulletData.getExplosionData() != null
                && (AttachmentDataUtils.isExplodeEnabled(gun, gunData) || bulletData.getExplosionData().isExplode())) {
            damage += bulletData.getExplosionData().getDamage() * SyncConfig.DAMAGE_BASE_MULTIPLIER.get();
        }
        return damage;
    }

    private static FireMode resolveActiveFireMode(ItemStack gun, IGun iGun, GunData gunData) {
        FireMode current = iGun.getFireMode(gun);
        if (current != null && current != FireMode.UNKNOWN) {
            return current;
        }
        List<FireMode> modes = gunData.getFireModeSet();
        if (modes != null && !modes.isEmpty()) {
            for (FireMode candidate : modes) {
                if (candidate != FireMode.UNKNOWN) {
                    return candidate;
                }
            }
            return modes.get(0);
        }
        return FireMode.SEMI;
    }

    private static double computeEffectiveRpm(
            GunData gunData, FireMode mode, List<Modifier> rpmModifiers, double boltTimeSec
    ) {
        if (mode == FireMode.BURST) {
            BurstData burst = gunData.getBurstData();
            int intraBpm = (burst != null && burst.getBpm() > 0) ? burst.getBpm() : 300;
            int count = (burst != null && burst.getCount() > 0) ? burst.getCount() : 1;
            double minInterval = (burst != null && burst.getMinInterval() > 0)
                    ? burst.getMinInterval()
                    : (count * 60.0 / intraBpm);
            double cycleSec = Math.max(minInterval, count * 60.0 / intraBpm) + boltTimeSec;
            return Math.max(1.0, (count * 60.0) / cycleSec);
        }
        int baseRpm = gunData.getRoundsPerMinute(mode);
        int modRpm = Mth.clamp((int) Math.round(AttachmentPropertyManager.eval(rpmModifiers, baseRpm)), 1, 1200);
        double cycleSec = (60.0 / modRpm) + boltTimeSec;
        return Math.max(1.0, 60.0 / cycleSec);
    }

    private static List<Modifier> collectSimpleModifiers(ItemStack gun, GunData gunData, String modifierId) {
        List<Modifier> modifiers = new ArrayList<>();
        AttachmentDataUtils.getAllAttachmentData(gun, gunData, attachmentData -> {
            var prop = attachmentData.getModifier().get(modifierId);
            if (prop != null && prop.getValue() instanceof Modifier modifier) {
                modifiers.add(modifier);
            }
        });
        return modifiers;
    }

    private static float computeInaccuracy(ItemStack gun, IGun iGun, GunData gunData, InaccuracyType type) {
        if (gunData.getInaccuracy() == null || !gunData.getInaccuracy().containsKey(type)) {
            return 0f;
        }
        FireMode fireMode = iGun.getFireMode(gun);
        GunFireModeAdjustData adjust = gunData.getFireModeAdjustData(fireMode);
        float addend = 0f;
        if (adjust != null) {
            addend = (type == InaccuracyType.AIM) ? adjust.getAimInaccuracy() : adjust.getOtherInaccuracy();
        }
        float base = gunData.getInaccuracy(type, addend);
        List<Modifier> modifiers = collectInaccuracyModifiers(gun, gunData, type);
        return Math.max(0f, (float) AttachmentPropertyManager.eval(modifiers, base));
    }

    private static List<Modifier> collectRpmModifiers(ItemStack gun, GunData gunData) {
        List<Modifier> modifiers = new ArrayList<>();
        AttachmentDataUtils.getAllAttachmentData(gun, gunData, attachmentData -> {
            var prop = attachmentData.getModifier().get(RpmModifier.ID);
            if (prop != null && prop.getValue() instanceof Modifier modifier) {
                modifiers.add(modifier);
            }
        });
        return modifiers;
    }

    @SuppressWarnings("unchecked")
    private static List<Modifier> collectInaccuracyModifiers(ItemStack gun, GunData gunData, InaccuracyType type) {
        List<Modifier> modifiers = new ArrayList<>();
        AttachmentDataUtils.getAllAttachmentData(gun, gunData, attachmentData -> {
            var prop = attachmentData.getModifier().get(InaccuracyModifier.ID);
            if (prop != null && prop.getValue() instanceof Map<?, ?> map) {
                Object entry = ((Map<InaccuracyType, Modifier>) map).get(type);
                if (entry instanceof Modifier modifier) {
                    modifiers.add(modifier);
                }
            }
        });
        return modifiers;
    }

    private static MutableComponent getFireModeName(FireMode mode) {
        return Component.translatable("tooltip.taczpickups.fire_mode." + mode.name().toLowerCase(Locale.ROOT));
    }

    private static String formatSeconds(double seconds) {
        return DEC_FORMAT.format(Math.max(0.0, seconds)) + "s";
    }
}