package com.cylee.taczpickups.client;

import com.cylee.taczpickups.item.AmmoPickupItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.client.renderer.item.AmmoItemRenderer;
import com.tacz.guns.client.resource.index.ClientAmmoIndex;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class AmmoPickupItemRenderer extends BlockEntityWithoutLevelRenderer {
    private final AmmoItemRenderer delegate;
    private final Map<ResourceLocation, ItemStack> displayStacks = new HashMap<>();

    public AmmoPickupItemRenderer(BlockEntityRenderDispatcher dispatcher, EntityModelSet entityModels) {
        super(dispatcher, entityModels);
        this.delegate = new AmmoItemRenderer(dispatcher, entityModels);
    }

    @Override
    public void renderByItem(@Nonnull ItemStack stack, @Nonnull ItemDisplayContext transformType,
                             @Nonnull PoseStack poseStack, @Nonnull MultiBufferSource buffer,
                             int packedLight, int packedOverlay) {
        ResourceLocation ammoId = resolveAmmoId(stack);
        if (ammoId == null) {
            return;
        }
        ItemStack displayStack = displayStacks.computeIfAbsent(
                ammoId,
                id -> AmmoItemBuilder.create().setId(id).build()
        );
        delegate.renderByItem(displayStack, transformType, poseStack, buffer, packedLight, packedOverlay);
    }

    private static ResourceLocation resolveAmmoId(ItemStack stack) {
        ResourceLocation id = AmmoPickupItem.getDisplayAmmoId(stack);
        if (id != null && TimelessAPI.getClientAmmoIndex(id).isPresent()) {
            return id;
        }
        if (TimelessAPI.getClientAmmoIndex(DefaultAssets.DEFAULT_AMMO_ID).isPresent()) {
            return DefaultAssets.DEFAULT_AMMO_ID;
        }
        for (Map.Entry<ResourceLocation, ClientAmmoIndex> entry : TimelessAPI.getAllClientAmmoIndex()) {
            return entry.getKey();
        }
        return null;
    }
}
