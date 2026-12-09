package com.cylee.taczpickups.item;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class IronAmmoBoxItem extends AbstractAmmoBox {
    private static final float REFILL_MAGAZINES = 1.25F;
    private static final int COOLDOWN_TICKS = 15 * 20;
    private static final float REQUIRED_MELEE_DAMAGE = 5.0F;
//    private static final int REGEN_DURATION_TICKS = 5 * 20;

    public IronAmmoBoxItem(Properties properties) {
        super(properties, REFILL_MAGAZINES, COOLDOWN_TICKS, REQUIRED_MELEE_DAMAGE);
    }
//
//    @Override
//    protected MobEffectInstance createExtraEffect() {
//        return new MobEffectInstance(MobEffects.REGENERATION, REGEN_DURATION_TICKS, 0);
//    }
}
