package com.cylee.taczpickups;

import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.cylee.taczpickups.item.AmmoPickupItem;
import com.cylee.taczpickups.item.GoldAmmoBoxItem;
import com.cylee.taczpickups.item.IronAmmoBoxItem;
import com.cylee.taczpickups.network.TaczPickupsNetwork;
import net.minecraft.world.item.Item;

@Mod(TaczPickups.MODID)
public final class TaczPickups {
    public static final String MODID = "taczpickups";
    public static final Logger LOGGER = LogManager.getLogger(MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final RegistryObject<Item> AMMO_PICKUP = ITEMS.register("ammo_pickup", () -> new AmmoPickupItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> IRON_AMMO_BOX = ITEMS.register("iron_ammo_box", () -> new IronAmmoBoxItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GOLD_AMMO_BOX = ITEMS.register("gold_ammo_box", () -> new GoldAmmoBoxItem(new Item.Properties().stacksTo(1)));

    public TaczPickups() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modEventBus);
        TaczPickupsAttributes.register(modEventBus);
        TaczPickupsNetwork.register();
    }
}
