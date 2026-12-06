package com.cylee.taczpickups.mixin;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.gui.overlay.GunHudOverlay;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = GunHudOverlay.class, remap = false)
public abstract class GunHudOverlayMixin {
    /** Render gun-bound reserve ammo using the standard HUD color instead of dummy-ammo cyan. */
    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/tacz/guns/api/item/IGun;useDummyAmmo(Lnet/minecraft/world/item/ItemStack;)Z",
                    remap = false
            ),
            remap = false
    )
    private boolean taczpickups$useStandardReserveColor(IGun iGun, ItemStack stack) {
        return false;
    }
}
