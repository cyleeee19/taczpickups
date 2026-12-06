package com.cylee.taczpickups.mixin;

import com.tacz.guns.item.ModernKineticGunItem;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import com.tacz.guns.resource.pojo.data.gun.GunReloadData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ModernKineticGunItem.class)
public abstract class ModernKineticGunItemMixin {
    /** Route INVENTORY reload completion through TACZ's magazine/dummy-reserve logic. */
    @Redirect(
            method = "defaultReloadFinishing",
            at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/GunReloadData;getType()Lcom/tacz/guns/resource/pojo/data/gun/FeedType;", remap = false),
            remap = false
    )
    private FeedType taczpickups$reloadFromGunReserve(GunReloadData reloadData) {
        FeedType type = reloadData.getType();
        return type == FeedType.INVENTORY ? FeedType.MAGAZINE : type;
    }

    @Redirect(
            method = "defaultReloadFinishing",
            at = @At(value = "INVOKE", target = "Lcom/tacz/guns/item/ModernKineticGunScriptAPI;isReloadingNeedConsumeAmmo()Z", remap = false),
            remap = false
    )
    private boolean taczpickups$consumeGunReserveInCreative(ModernKineticGunScriptAPI api) {
        boolean requiresAmmo = api.isReloadingNeedConsumeAmmo();
        FeedType type = api.getGunIndex().getGunData().getReloadData().getType();
        return requiresAmmo || type == FeedType.INVENTORY;
    }
}
