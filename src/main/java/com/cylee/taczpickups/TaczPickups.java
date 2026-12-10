package com.cylee.taczpickups;

import com.cylee.taczpickups.config.AmmoBoxDefinition;
import com.cylee.taczpickups.config.AmmoBoxRegistry;
import com.cylee.taczpickups.item.AmmoBoxItem;
import com.cylee.taczpickups.item.AmmoPickupItem;
import com.cylee.taczpickups.network.TaczPickupsNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(TaczPickups.MODID)
public final class TaczPickups {
    public static final String MODID = "taczpickups";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<Item> AMMO_PICKUP =
            ITEMS.register("ammo_pickup", () -> new AmmoPickupItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> AMMO_BOX =
            ITEMS.register("ammo_box", () -> new AmmoBoxItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<CreativeModeTab> CREATIVE_TAB = CREATIVE_TABS.register(
            "taczpickups",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.taczpickups"))
                    .icon(() -> AmmoBoxItem.createStack(AmmoBoxRegistry.getDefaultId()))
                    .displayItems((parameters, output) -> {
                        output.accept(AMMO_PICKUP.get());
                        for (AmmoBoxDefinition def : AmmoBoxRegistry.getAll()) {
                            output.accept(AmmoBoxItem.createStack(def.id()));
                        }
                    })
                    .build()
    );

    public TaczPickups() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        TaczPickupsAttributes.register(modEventBus);
        TaczPickupsEffects.register(modEventBus);
        modEventBus.addListener(this::onCommonSetup);
        TaczPickupsNetwork.register();
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        AmmoBoxRegistry.reloadFromDisk();
    }
}
