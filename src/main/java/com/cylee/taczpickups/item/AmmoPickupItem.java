package com.cylee.taczpickups.item;

import com.cylee.taczpickups.client.AmmoPickupItemRenderer;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.resource.index.CommonAmmoIndex;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class AmmoPickupItem extends Item {
    public static final String DISPLAY_AMMO_TAG = "DisplayAmmoId";

    public AmmoPickupItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static ResourceLocation getDisplayAmmoId(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(DISPLAY_AMMO_TAG, Tag.TAG_STRING)) {
            return ResourceLocation.tryParse(tag.getString(DISPLAY_AMMO_TAG));
        }
        return null;
    }

    public static void setDisplayAmmoId(ItemStack stack, ResourceLocation ammoId) {
        stack.getOrCreateTag().putString(DISPLAY_AMMO_TAG, ammoId.toString());
    }

    public static boolean assignRandomDisplayAmmo(ItemStack stack, RandomSource random) {
        List<ResourceLocation> ammoIds = new ArrayList<>();

//       old system for randomly selecting ammoIds from any tacz ammo
//        for (Map.Entry<ResourceLocation, CommonAmmoIndex> entry : TimelessAPI.getAllCommonAmmoIndex()) {
//            ammoIds.add(entry.getKey());
//        }

        ammoIds.add(new ResourceLocation("tacz", "9mm"));
        ammoIds.add(new ResourceLocation("tacz", "45acp"));
        ammoIds.add(new ResourceLocation("tacz", "762x25"));
        ammoIds.add(new ResourceLocation("tacz", "556x45"));
        ammoIds.add(new ResourceLocation("tacz", "46x30"));
        ammoIds.add(new ResourceLocation("tacz", "57x28"));
        ammoIds.add(new ResourceLocation("tacz", "58x42"));
        ammoIds.add(new ResourceLocation("tacz", "762x39"));
        ammoIds.add(new ResourceLocation("tacz", "308"));
        ammoIds.add(new ResourceLocation("tacz", "762x54"));
        ammoIds.add(new ResourceLocation("tacz", "50bmg"));
        ammoIds.add(new ResourceLocation("tacz", "338"));
        ammoIds.add(new ResourceLocation("tacz", "357mag"));
        ammoIds.add(new ResourceLocation("tacz", "30_06"));
        ammoIds.add(new ResourceLocation("tacz", "12g"));

        if (ammoIds.isEmpty()) {
            return false;
        }
        ResourceLocation chosen = ammoIds.get(random.nextInt(ammoIds.size()));
        setDisplayAmmoId(stack, chosen);
        return true;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    Minecraft minecraft = Minecraft.getInstance();
                    renderer = new AmmoPickupItemRenderer(
                            minecraft.getBlockEntityRenderDispatcher(),
                            minecraft.getEntityModels()
                    );
                }
                return renderer;
            }
        });
    }
}
