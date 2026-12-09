package com.cylee.taczpickups.client;

import com.cylee.taczpickups.TaczPickups;
import com.cylee.taczpickups.TaczPickupsAttributes;
import com.cylee.taczpickups.item.AbstractAmmoBox;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.IItemDecorator;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = TaczPickups.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AmmoBoxClientSetup {
    private AmmoBoxClientSetup() {}

    public static int getClientAmmoBoxGunRefills() {
        return TaczPickupsAttributes.getAmmoBoxGunRefills(Minecraft.getInstance().player);
    }

    private static List<AbstractAmmoBox> allAmmoBoxes() {
        List<AbstractAmmoBox> boxes = new ArrayList<>();
        for (RegistryObject<Item> entry : TaczPickups.ITEMS.getEntries()) {
            if (entry.get() instanceof AbstractAmmoBox box) {
                boxes.add(box);
            }
        }
        return boxes;
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        ResourceLocation rechargingProperty = new ResourceLocation(TaczPickups.MODID, "recharging");
        event.enqueueWork(() -> {
            for (AbstractAmmoBox box : allAmmoBoxes()) {
                ItemProperties.register(
                        box,
                        rechargingProperty,
                        (stack, level, entity, seed) -> AbstractAmmoBox.isRecharging(stack) ? 1.0F : 0.0F
                );
            }
        });
    }

    @SubscribeEvent
    public static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        for (AbstractAmmoBox box : allAmmoBoxes()) {
            int tint = box.getTintColor();
            event.register((stack, tintIndex) -> tintIndex > 0 ? -1 : tint, box);
        }
    }

    @SubscribeEvent
    public static void onRegisterItemDecorations(RegisterItemDecorationsEvent event) {
        IItemDecorator pendingMeleeOverlay = (guiGraphics, font, stack, xOffset, yOffset) -> {
            if (AbstractAmmoBox.isRecharging(stack)
                    && AbstractAmmoBox.isTimeReady(stack)
                    && !AbstractAmmoBox.isMeleeReady(stack)) {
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
        for (AbstractAmmoBox box : allAmmoBoxes()) {
            event.register(box, pendingMeleeOverlay);
        }
    }
}
