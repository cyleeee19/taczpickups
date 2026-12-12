package com.cylee.taczpickups.mixin;

import com.tacz.guns.item.AmmoBoxItem;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AmmoBoxItem.class, remap = false)
public abstract class TaczAmmoBoxItemMixin {
    /** Hide all TACZ ammo box items from creative tabs and JEI's ingredient list. */
    @Inject(method = "fillItemCategory", at = @At("HEAD"), cancellable = true, remap = false)
    private static void taczpickups$hideTaczAmmoBoxFromCreativeTab(CreativeModeTab.Output output, CallbackInfo ci) {
        ci.cancel();
    }
}
