package com.cylee.taczpickups.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "com.tacz.guns.client.gui.GunSmithTableScreen$RecipeSortKey", remap = false)
public interface RecipeSortKeyAccessor {
    @Accessor("sort")
    int taczpickups$getSort();

    @Accessor("recipeId")
    String taczpickups$getRecipeId();
}