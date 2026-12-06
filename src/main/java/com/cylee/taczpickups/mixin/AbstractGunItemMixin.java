package com.cylee.taczpickups.mixin;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractGunItem.class)
public abstract class AbstractGunItemMixin {
    /** Inventory-fed guns become magazine-fed, with their reserve held in DummyAmmo. */
    @Inject(method = "useInventoryAmmo", at = @At("HEAD"), cancellable = true, remap = false)
    private void taczpickups$useGunBoundAmmo(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        TimelessAPI.getCommonGunIndex(((com.tacz.guns.api.item.IGun) this).getGunId(stack))
                .ifPresent(index -> {
                    if (index.getGunData().getReloadData().getType() == FeedType.INVENTORY) {
                        cir.setReturnValue(false);
                    }
                });
    }
}
