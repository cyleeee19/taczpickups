package com.cylee.taczpickups.client;

import com.cylee.taczpickups.TaczPickups;
import com.cylee.taczpickups.TaczPickupsAttributes;
import com.cylee.taczpickups.config.AmmoBoxDefinition;
import com.cylee.taczpickups.config.AmmoBoxRegistry;
import com.cylee.taczpickups.item.AmmoBoxItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.IItemDecorator;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = TaczPickups.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AmmoBoxClientSetup {
    private static final ResourceLocation CLOSED_BASE_MODEL =
            new ResourceLocation(TaczPickups.MODID, "item/ammo_box_base_close");
    private static final ResourceLocation OPEN_BASE_MODEL =
            new ResourceLocation(TaczPickups.MODID, "item/ammo_box_base_open");

    private AmmoBoxClientSetup() {}

    public static int getClientAmmoBoxGunRefills() {
        return TaczPickupsAttributes.getAmmoBoxGunRefills(Minecraft.getInstance().player);
    }

    public static double getClientAmmoBoxBuffDurationMultiplier() {
        return TaczPickupsAttributes.getAmmoBoxBuffDurationMultiplier(Minecraft.getInstance().player);
    }

    public static double getClientAmmoBoxBuffEffectMultiplier() {
        return TaczPickupsAttributes.getAmmoBoxBuffEffectMultiplier(Minecraft.getInstance().player);
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        AmmoBoxRegistry.setOnClientSyncCallback(AmmoBoxBakedModel::clearCache);
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> AmmoBoxRegistry.clearClientSynced());
    }

    @SubscribeEvent
    public static void onRegisterAdditionalModels(ModelEvent.RegisterAdditional event) {
        event.register(CLOSED_BASE_MODEL);
        event.register(OPEN_BASE_MODEL);
    }

    @SubscribeEvent
    public static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        BakedModel closedBase = event.getModels().get(CLOSED_BASE_MODEL);
        BakedModel openBase = event.getModels().get(OPEN_BASE_MODEL);
        if (closedBase == null || openBase == null) {
            TaczPickups.LOGGER.error("Failed to locate base ammo box models for AmmoBoxBakedModel");
            return;
        }
        ModelResourceLocation itemModelLoc = new ModelResourceLocation(TaczPickups.AMMO_BOX.getId(), "inventory");
        event.getModels().put(itemModelLoc, new AmmoBoxBakedModel(closedBase, openBase));
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            AmmoBoxDefinition def = AmmoBoxItem.getDefinition(stack);
            return switch (tintIndex) {
                case 0 -> def.bodyTint();
                case 1 -> def.ringTint();
                default -> -1;
            };
        }, TaczPickups.AMMO_BOX.get());
    }

    @SubscribeEvent
    public static void onRegisterItemDecorations(RegisterItemDecorationsEvent event) {
        IItemDecorator pendingMeleeOverlay = (guiGraphics, font, stack, xOffset, yOffset) -> {
            if (AmmoBoxItem.isRecharging(stack)
                    && AmmoBoxItem.isTimeReady(stack)
                    && !AmmoBoxItem.isMeleeReady(stack)) {
                guiGraphics.fill(
                        RenderType.guiOverlay(),
                        xOffset, yOffset,
                        xOffset + 16, yOffset + 16,
                        0x7FFFFFFF
                );
                return true;
            }
            return false;
        };
        event.register(TaczPickups.AMMO_BOX.get(), pendingMeleeOverlay);
    }
}
