package com.cylee.taczpickups;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;

public final class TaczPickupsAttributes {
    public static final int DEFAULT_AMMO_BOX_GUN_REFILLS = 3;
    public static final double DEFAULT_PICKUP_REFILL_MAGAZINES = 0.5D;
    public static final double DEFAULT_PICKUP_RADIUS = 1.0D;

    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, TaczPickups.MODID);

    public static final RegistryObject<Attribute> AMMO_BOX_GUN_REFILLS = ATTRIBUTES.register(
            "ammo_box_gun_refills",
            () -> new RangedAttribute(
                    "attribute.name." + TaczPickups.MODID + ".ammo_box_gun_refills",
                    DEFAULT_AMMO_BOX_GUN_REFILLS,
                    0.0D,
                    1024.0D
            ).setSyncable(true)
    );

    public static final RegistryObject<Attribute> PICKUP_REFILL_MAGAZINES = ATTRIBUTES.register(
            "pickup_refill_magazines",
            () -> new RangedAttribute(
                    "attribute.name." + TaczPickups.MODID + ".pickup_refill_magazines",
                    DEFAULT_PICKUP_REFILL_MAGAZINES,
                    0.0D,
                    1024.0D
            ).setSyncable(true)
    );

    public static final RegistryObject<Attribute> PICKUP_RADIUS = ATTRIBUTES.register(
            "pickup_radius",
            () -> new RangedAttribute(
                    "attribute.name." + TaczPickups.MODID + ".pickup_radius",
                    DEFAULT_PICKUP_RADIUS,
                    0.0D,
                    64.0D
            ).setSyncable(true)
    );

    private TaczPickupsAttributes() {}

    public static void register(IEventBus modEventBus) {
        ATTRIBUTES.register(modEventBus);
        modEventBus.addListener(TaczPickupsAttributes::onEntityAttributeModification);
    }

    private static void onEntityAttributeModification(EntityAttributeModificationEvent event) {
        if (!event.has(EntityType.PLAYER, AMMO_BOX_GUN_REFILLS.get())) {
            event.add(EntityType.PLAYER, AMMO_BOX_GUN_REFILLS.get());
        }
        if (!event.has(EntityType.PLAYER, PICKUP_REFILL_MAGAZINES.get())) {
            event.add(EntityType.PLAYER, PICKUP_REFILL_MAGAZINES.get());
        }
        if (!event.has(EntityType.PLAYER, PICKUP_RADIUS.get())) {
            event.add(EntityType.PLAYER, PICKUP_RADIUS.get());
        }
    }

    public static int getAmmoBoxGunRefills(@Nullable Player player) {
        if (player != null && player.getAttributes().hasAttribute(AMMO_BOX_GUN_REFILLS.get())) {
            return Math.max(0, (int) Math.floor(player.getAttributeValue(AMMO_BOX_GUN_REFILLS.get())));
        }
        return DEFAULT_AMMO_BOX_GUN_REFILLS;
    }

    public static double getPickupRefillMagazines(@Nullable Player player) {
        if (player != null && player.getAttributes().hasAttribute(PICKUP_REFILL_MAGAZINES.get())) {
            return Math.max(0.0D, player.getAttributeValue(PICKUP_REFILL_MAGAZINES.get()));
        }
        return DEFAULT_PICKUP_REFILL_MAGAZINES;
    }

    public static double getPickupRadius(@Nullable Player player) {
        if (player != null && player.getAttributes().hasAttribute(PICKUP_RADIUS.get())) {
            return Math.max(0.0D, player.getAttributeValue(PICKUP_RADIUS.get()));
        }
        return DEFAULT_PICKUP_RADIUS;
    }
}
