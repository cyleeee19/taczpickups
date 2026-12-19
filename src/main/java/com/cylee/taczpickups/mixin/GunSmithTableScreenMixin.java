package com.cylee.taczpickups.mixin;

import com.tacz.guns.client.gui.GunSmithTableScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Comparator;

@Mixin(value = GunSmithTableScreen.class, remap = false)
public abstract class GunSmithTableScreenMixin {
    @Shadow
    @Final
    @Mutable
    private static Comparator<Object> RECIPE_ORDER;

    /** Sort gunsmith table recipes directly by sort value (with recipeId tie-breaker), ignoring namespace. */
    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void taczpickups$sortBySortValueOnly(CallbackInfo ci) {
        RECIPE_ORDER = Comparator
                .comparingInt((Object key) -> ((RecipeSortKeyAccessor) key).taczpickups$getSort())
                .thenComparing((Object key) -> ((RecipeSortKeyAccessor) key).taczpickups$getRecipeId());
    }
}