package com.cylee.taczpickups.client;

import com.cylee.taczpickups.TaczPickups;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public final class AmmoPickupHudOverlay implements IGuiOverlay {
    private static final long TOTAL_DURATION_MS = 1600L;
    private static final long FLASH_DURATION_MS = 450L;
    private static final long FADE_START_MS = 1050L;

    private static long lastPickupTimeMs = -1L;
    private static int displayedAmount = 0;

    public static void show(int amount) {
        if (amount <= 0) {
            return;
        }
        long now = Util.getMillis();
        if (lastPickupTimeMs >= 0 && (now - lastPickupTimeMs) < TOTAL_DURATION_MS) {
            displayedAmount += amount;
        } else {
            displayedAmount = amount;
        }
        lastPickupTimeMs = now;
    }

    public static void reset() {
        lastPickupTimeMs = -1L;
        displayedAmount = 0;
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        if (lastPickupTimeMs < 0 || displayedAmount <= 0) {
            return;
        }
        long elapsed = Util.getMillis() - lastPickupTimeMs;
        if (elapsed < 0 || elapsed >= TOTAL_DURATION_MS) {
            reset();
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator()) {
            return;
        }

        String text = "+" + displayedAmount + " ammo";
        Font font = mc.font;
        int textWidth = font.width(text);

        // Position directly above TACZ's GunHudOverlay ammo display (which starts at width - 70, height - 43)
        int x = Math.min(width - 70, width - textWidth - 6);
        float floatOffset = elapsed > FADE_START_MS
                ? ((float) (elapsed - FADE_START_MS) / (TOTAL_DURATION_MS - FADE_START_MS)) * 4.0F
                : 0.0F;
        int y = (int) (height - 56 - floatOffset);

        // Flash between bright white and standard HUD grey during the initial flash window, then fade out
        int rgb;
        if (elapsed < FLASH_DURATION_MS) {
            float pulse = 0.5F + 0.5F * Mth.cos((elapsed / (float) FLASH_DURATION_MS) * Mth.TWO_PI * 2.0F);
            int c = Mth.lerpInt(pulse, 0xAA, 0xFF);
            rgb = (c << 16) | (c << 8) | c;
        } else {
            rgb = 0xFFFFFF;
        }

        int alpha = 255;
        if (elapsed > FADE_START_MS) {
            float fade = 1.0F - (float) (elapsed - FADE_START_MS) / (TOTAL_DURATION_MS - FADE_START_MS);
            alpha = Mth.clamp((int) (fade * 255.0F), 0, 255);
        }
        if (alpha <= 4) {
            return;
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.drawString(font, text, x, y, (alpha << 24) | rgb, true);
        RenderSystem.disableBlend();
    }

    @Mod.EventBusSubscriber(modid = TaczPickups.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModClientEvents {
        private ModClientEvents() {}

        @SubscribeEvent
        public static void registerOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("ammo_pickup_flash", new AmmoPickupHudOverlay());
        }
    }

    @Mod.EventBusSubscriber(modid = TaczPickups.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeClientEvents {
        private ForgeClientEvents() {}

        @SubscribeEvent
        public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            reset();
        }
    }
}
