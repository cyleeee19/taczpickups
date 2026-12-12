package com.cylee.taczpickups.mixin;

import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.crafting.GunSmithTableRecipe;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {
    @Inject(method = "byType", at = @At("RETURN"), cancellable = true)
    private <C extends Container, T extends Recipe<C>> void taczpickups$filterByType(
            RecipeType<T> recipeType,
            CallbackInfoReturnable<Map<ResourceLocation, T>> cir
    ) {
        Map<ResourceLocation, T> map = cir.getReturnValue();
        if (map == null || map.isEmpty()) {
            return;
        }
        boolean anyHidden = false;
        for (T recipe : map.values()) {
            if (taczpickups$isHiddenRecipe(recipe)) {
                anyHidden = true;
                break;
            }
        }
        if (!anyHidden) {
            return;
        }
        Map<ResourceLocation, T> filtered = new LinkedHashMap<>(map.size());
        for (Map.Entry<ResourceLocation, T> entry : map.entrySet()) {
            if (!taczpickups$isHiddenRecipe(entry.getValue())) {
                filtered.put(entry.getKey(), entry.getValue());
            }
        }
        cir.setReturnValue(filtered);
    }

    @Inject(method = "byKey", at = @At("RETURN"), cancellable = true)
    private void taczpickups$filterByKey(
            ResourceLocation recipeId,
            CallbackInfoReturnable<Optional<? extends Recipe<?>>> cir
    ) {
        Optional<? extends Recipe<?>> result = cir.getReturnValue();
        if (result.isPresent() && taczpickups$isHiddenRecipe(result.get())) {
            cir.setReturnValue(Optional.empty());
        }
    }

    @Inject(method = "getRecipes", at = @At("RETURN"), cancellable = true)
    private void taczpickups$filterGetRecipes(CallbackInfoReturnable<Collection<Recipe<?>>> cir) {
        Collection<Recipe<?>> recipes = cir.getReturnValue();
        if (recipes == null || recipes.isEmpty()) {
            return;
        }
        boolean anyHidden = false;
        for (Recipe<?> recipe : recipes) {
            if (taczpickups$isHiddenRecipe(recipe)) {
                anyHidden = true;
                break;
            }
        }
        if (!anyHidden) {
            return;
        }
        List<Recipe<?>> filtered = new ArrayList<>(recipes.size());
        for (Recipe<?> recipe : recipes) {
            if (!taczpickups$isHiddenRecipe(recipe)) {
                filtered.add(recipe);
            }
        }
        cir.setReturnValue(filtered);
    }

    @Unique
    private static boolean taczpickups$isHiddenRecipe(Recipe<?> recipe) {
        if (recipe instanceof GunSmithTableRecipe gunSmithRecipe) {
            ItemStack output = gunSmithRecipe.getOutput();
            return !output.isEmpty() && taczpickups$isHiddenOutput(output);
        }
        try {
            ItemStack output = recipe.getResultItem(RegistryAccess.EMPTY);
            return !output.isEmpty() && taczpickups$isHiddenOutput(output);
        } catch (Exception ignored) {
            return false;
        }
    }

    @Unique
    private static boolean taczpickups$isHiddenOutput(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof IAmmo || item instanceof IAmmoBox;
    }
}
