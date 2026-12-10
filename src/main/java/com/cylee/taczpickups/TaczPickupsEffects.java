package com.cylee.taczpickups;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

public final class TaczPickupsEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, TaczPickups.MODID);

    public static final RegistryObject<MobEffect> AMMO_BOX_COOLDOWN = MOB_EFFECTS.register(
            "ammo_box_cooldown",
            () -> new IndicatorMobEffect(MobEffectCategory.NEUTRAL, 0xE8A631)
    );

    public static final RegistryObject<MobEffect> AMMO_BOX_BUFF = MOB_EFFECTS.register(
            "ammo_box_buff",
            () -> new IndicatorMobEffect(MobEffectCategory.BENEFICIAL, 0xFFD43B)
    );

    private TaczPickupsEffects() {}

    public static void register(IEventBus modEventBus) {
        MOB_EFFECTS.register(modEventBus);
    }

    private static final class IndicatorMobEffect extends MobEffect {
        private IndicatorMobEffect(MobEffectCategory category, int color) {
            super(category, color);
        }

        @Override
        public List<ItemStack> getCurativeItems() {
            return List.of();
        }
    }
}
