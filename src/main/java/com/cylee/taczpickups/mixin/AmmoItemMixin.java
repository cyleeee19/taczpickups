package com.cylee.taczpickups.mixin;

import com.tacz.guns.item.AmmoItem;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AmmoItem.class, remap = false)
public abstract class AmmoItemMixin {
    /** Hide all TACZ ammo items from creative tabs and JEI's ingredient list. */
    @Inject(method = "fillItemCategory", at = @At("HEAD"), cancellable = true, remap = false)
    private static void taczpickups$hideAmmoFromCreativeTab(CallbackInfoReturnable<NonNullList<ItemStack>> cir) {
        cir.setReturnValue(NonNullList.create());
    }
}
