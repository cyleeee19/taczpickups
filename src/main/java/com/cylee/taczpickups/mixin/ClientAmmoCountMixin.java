package com.cylee.taczpickups.mixin;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.gameplay.ClientAmmoCount;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ClientAmmoCount.class, remap = false)
public abstract class ClientAmmoCountMixin {
    /** Creative players still display the finite gun-bound reserve amount. */
    @Inject(method = "get", at = @At("HEAD"), cancellable = true, remap = false)
    private static void taczpickups$showFiniteReserve(LocalPlayer player, ItemStack gun, IGun iGun,
                                                       CallbackInfoReturnable<Integer> cir) {
        if (iGun.useDummyAmmo(gun)) {
            cir.setReturnValue(Math.max(0, Math.min(iGun.getDummyAmmoAmount(gun), ClientAmmoCount.MAX_DISPLAY_COUNT)));
        }
    }
}
