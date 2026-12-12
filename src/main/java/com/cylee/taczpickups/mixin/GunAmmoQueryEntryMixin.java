package com.cylee.taczpickups.mixin;

import com.tacz.guns.compat.jei.entry.GunAmmoQueryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = GunAmmoQueryEntry.class, remap = false)
public abstract class GunAmmoQueryEntryMixin {
    /** Return no entries so JEI hides both GunAmmoQueryCategory and AmmoQueryCategory without needing a JEI dependency. */
    @Inject(method = "getAllGunAmmoQueryEntries", at = @At("HEAD"), cancellable = true, remap = false)
    private static void taczpickups$hideAmmoQueryEntries(CallbackInfoReturnable<List<GunAmmoQueryEntry>> cir) {
        cir.setReturnValue(List.of());
    }
}
