package com.cylee.taczpickups.mixin;

import com.cylee.taczpickups.client.tooltip.GunTooltipStats;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.tooltip.ClientGunTooltip;
import com.tacz.guns.item.GunTooltipPart;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ClientGunTooltip.class)
public abstract class ClientGunTooltipMixin {
    @Shadow(remap = false)
    @Final
    private ItemStack gun;

    @Shadow(remap = false)
    @Final
    private IGun iGun;

    @Shadow(remap = false)
    @Final
    private CommonGunIndex gunIndex;

    @Shadow(remap = false)
    private @Nullable List<FormattedCharSequence> desc;

    @Shadow(remap = false)
    private @Nullable MutableComponent gunType;

    @Shadow(remap = false)
    private MutableComponent damage;

    @Shadow(remap = false)
    private MutableComponent weight;

    @Shadow(remap = false)
    private MutableComponent tips;

    @Shadow(remap = false)
    private @Nullable MutableComponent packInfo;

    @Shadow(remap = false)
    private int maxWidth;

    @Shadow(remap = false)
    private boolean shouldShow(GunTooltipPart part) {
        throw new AssertionError();
    }

    @Unique
    private @Nullable MutableComponent taczpickups$fireModes;

    @Unique
    private @Nullable MutableComponent taczpickups$magSize;

    @Unique
    private @Nullable MutableComponent taczpickups$reloadSpeed;

    @Unique
    private @Nullable MutableComponent taczpickups$inaccuracy;

    @Unique
    private @Nullable MutableComponent taczpickups$drawPutAway;

    @Unique
    private @Nullable MutableComponent taczpickups$maxHeat;

    @Unique
    private @Nullable GunTooltipStats.ShiftDetails taczpickups$shiftDetails;

    @Inject(method = "getText", at = @At("TAIL"), remap = false)
    private void taczpickups$buildCustomText(CallbackInfo ci) {
        Font font = Minecraft.getInstance().font;
        int width = 0;

        if (shouldShow(GunTooltipPart.DESCRIPTION) && this.desc != null) {
            for (FormattedCharSequence sequence : this.desc) {
                width = Math.max(width, font.width(sequence));
            }
        }

        if (shouldShow(GunTooltipPart.BASE_INFO)) {
            this.taczpickups$fireModes = GunTooltipStats.buildFireModesLine(this.gun, this.iGun, this.gunIndex);
            this.taczpickups$magSize = GunTooltipStats.buildMagazineSizeLine(this.gun, this.iGun, this.gunIndex);
            this.taczpickups$reloadSpeed = GunTooltipStats.buildReloadSpeedLine(this.gun, this.iGun, this.gunIndex);
            this.taczpickups$inaccuracy = GunTooltipStats.buildInaccuracyLine(this.gun, this.iGun, this.gunIndex);
            this.taczpickups$drawPutAway = GunTooltipStats.buildDrawPutAwayLine(this.gunIndex);
            this.taczpickups$maxHeat = GunTooltipStats.buildMaxHeatLine(this.gunIndex);

            if (this.gunType != null) {
                width = Math.max(width, font.width(this.gunType));
            }
            if (this.damage != null) {
                for (Component sibling : this.damage.getSiblings()) {
                    if (sibling instanceof MutableComponent mutable) {
                        mutable.withStyle(ChatFormatting.GOLD);
                    }
                }
                width = Math.max(width, font.width(this.damage));
            }
            width = Math.max(width, font.width(this.taczpickups$fireModes));
            width = Math.max(width, font.width(this.taczpickups$magSize));
            width = Math.max(width, font.width(this.taczpickups$reloadSpeed));
            width = Math.max(width, font.width(this.taczpickups$inaccuracy));
            width = Math.max(width, font.width(this.taczpickups$drawPutAway));
            if (this.taczpickups$maxHeat != null) {
                width = Math.max(width, font.width(this.taczpickups$maxHeat));
            }
            if (Screen.hasShiftDown()) {
                this.taczpickups$shiftDetails = GunTooltipStats.buildShiftDetails(this.gun, this.iGun, this.gunIndex);
                width = Math.max(width, font.width(this.taczpickups$shiftDetails.pierce()));
                width = Math.max(width, font.width(this.taczpickups$shiftDetails.armorPierce()));
                width = Math.max(width, font.width(this.taczpickups$shiftDetails.headshotMultiplier()));
                width = Math.max(width, font.width(this.taczpickups$shiftDetails.burstDps()));
                width = Math.max(width, font.width(this.taczpickups$shiftDetails.sustainedDps()));
                width = Math.max(width, font.width(this.taczpickups$shiftDetails.damagePerMag()));
            } else {
                this.taczpickups$shiftDetails = null;
            }
        }

        if (shouldShow(GunTooltipPart.EXTRA_DAMAGE_INFO) && this.weight != null) {
            width = Math.max(width, font.width(this.weight));
        }

        if (shouldShow(GunTooltipPart.UPGRADES_TIP) && this.tips != null) {
            this.tips = this.tips.copy().append(
                    Component.translatable("tooltip.taczpickups.gun.shift_hint")
                            .withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC)
            );
            width = Math.max(width, font.width(this.tips));
        }

        if (shouldShow(GunTooltipPart.PACK_INFO) && this.packInfo != null) {
            width = Math.max(width, font.width(this.packInfo));
        }

        this.maxWidth = width;
    }

    @Inject(method = "getHeight", at = @At("HEAD"), cancellable = true)
    private void taczpickups$getCustomHeight(CallbackInfoReturnable<Integer> cir) {
        int height = 0;
        if (shouldShow(GunTooltipPart.DESCRIPTION) && this.desc != null) {
            height += 10 * this.desc.size() + 2;
        }
        if (shouldShow(GunTooltipPart.BASE_INFO)) {
            height += 4;
            if (this.gunType != null) {
                height += 10;
            }
            height += 60; // damage, firemode(rpm), magazine size, reload speed, inaccuracy, draw/put-away
            if (this.taczpickups$maxHeat != null) {
                height += 10;
            }
            if (this.taczpickups$shiftDetails != null) {
                height += 64; // 4px gap + 6 lines (pierce, armor pierce, headshot, burst dps, sustained dps, dmg/mag)
            }
        }
        if (shouldShow(GunTooltipPart.EXTRA_DAMAGE_INFO) && this.weight != null) {
            height += 14;
        }
        if (shouldShow(GunTooltipPart.UPGRADES_TIP) && this.tips != null) {
            height += 14;
        }
        if (shouldShow(GunTooltipPart.PACK_INFO) && this.packInfo != null) {
            height += 14;
        }
        cir.setReturnValue(height);
    }

    @Inject(method = "renderText", at = @At("HEAD"), cancellable = true)
    private void taczpickups$renderCustomText(
            Font font, int pX, int pY, Matrix4f matrix4f, MultiBufferSource.BufferSource bufferSource, CallbackInfo ci
    ) {
        int yOffset = pY;

        if (shouldShow(GunTooltipPart.DESCRIPTION) && this.desc != null) {
            yOffset += 2;
            for (FormattedCharSequence sequence : this.desc) {
                font.drawInBatch(sequence, pX, yOffset, 0xAAAAAA, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
            }
        }

        if (shouldShow(GunTooltipPart.BASE_INFO)) {
            yOffset += 4;
            if (this.gunType != null) {
                font.drawInBatch(this.gunType, pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
            }
            if (this.damage != null) {
                font.drawInBatch(this.damage, pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
            }
            if (this.taczpickups$fireModes != null) {
                font.drawInBatch(this.taczpickups$fireModes, pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
            }
            if (this.taczpickups$magSize != null) {
                font.drawInBatch(this.taczpickups$magSize, pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
            }
            if (this.taczpickups$reloadSpeed != null) {
                font.drawInBatch(this.taczpickups$reloadSpeed, pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
            }
            if (this.taczpickups$inaccuracy != null) {
                font.drawInBatch(this.taczpickups$inaccuracy, pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
            }
            if (this.taczpickups$drawPutAway != null) {
                font.drawInBatch(this.taczpickups$drawPutAway, pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
            }
            if (this.taczpickups$maxHeat != null) {
                font.drawInBatch(this.taczpickups$maxHeat, pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
            }
            if (this.taczpickups$shiftDetails != null) {
                yOffset += 4;
                font.drawInBatch(this.taczpickups$shiftDetails.pierce(), pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
                font.drawInBatch(this.taczpickups$shiftDetails.armorPierce(), pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
                font.drawInBatch(this.taczpickups$shiftDetails.headshotMultiplier(), pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
                font.drawInBatch(this.taczpickups$shiftDetails.burstDps(), pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
                font.drawInBatch(this.taczpickups$shiftDetails.sustainedDps(), pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
                font.drawInBatch(this.taczpickups$shiftDetails.damagePerMag(), pX, yOffset, 0x888888, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                yOffset += 10;
            }
        }

        if (shouldShow(GunTooltipPart.EXTRA_DAMAGE_INFO) && this.weight != null) {
            yOffset += 4;
            font.drawInBatch(this.weight, pX, yOffset, 0xFFFFFF, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
            yOffset += 10;
        }

        if (shouldShow(GunTooltipPart.UPGRADES_TIP) && this.tips != null) {
            yOffset += 4;
            font.drawInBatch(this.tips, pX, yOffset, 0xFFFFFF, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
            yOffset += 10;
        }

        if (shouldShow(GunTooltipPart.PACK_INFO) && this.packInfo != null) {
            yOffset += 4;
            font.drawInBatch(this.packInfo, pX, yOffset, 0xFFFFFF, false, matrix4f, bufferSource, Font.DisplayMode.NORMAL, 0, 0xF000F0);
        }

        ci.cancel();
    }

    @Inject(method = "renderImage", at = @At("HEAD"), cancellable = true)
    private void taczpickups$skipAmmoIcon(Font font, int pX, int pY, GuiGraphics guiGraphics, CallbackInfo ci) {
        ci.cancel();
    }
}