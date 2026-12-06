package com.cylee.taczpickups.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

public class GoldAmmoBoxItem extends AbstractAmmoBox {
    private static final float REFILL_FRACTION = 0.75F;
    private static final int MAX_GUNS_REFILLED = 3;
    private static final int COOLDOWN_TICKS = 20 * 20;
    private static final float REQUIRED_MELEE_DAMAGE = 10.0F;
    private static final int REGEN_DURATION_TICKS = 5 * 20;

    public GoldAmmoBoxItem(Properties properties) {
        super(properties, REFILL_FRACTION, MAX_GUNS_REFILLED, COOLDOWN_TICKS, REQUIRED_MELEE_DAMAGE);
    }

    @Override
    protected MobEffectInstance createExtraEffect() {
        return new MobEffectInstance(MobEffects.REGENERATION, REGEN_DURATION_TICKS, 0);
    }

    @Override
    public Component getName(ItemStack stack) {
        return super.getName(stack).copy().withStyle(ChatFormatting.YELLOW);
    }
}
