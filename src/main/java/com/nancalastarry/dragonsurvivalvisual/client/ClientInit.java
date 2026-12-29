package com.nancalastarry.dragonsurvivalvisual.client;

import com.nancalastarry.dragonsurvivalvisual.client.gui.VisualConfigScreen;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Client-only initialization entrypoint separated from the main @Mod class so
 * dedicated servers never touch client-only classes during classloading.
 */
public final class ClientInit {
    private ClientInit() {
    }

    public static void init() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, BridgeConfig.SPEC);
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(ClientInit::clientSetup);
        modEventBus.addListener(ClientEvents::onRegisterKeyMappings);
        MinecraftForge.EVENT_BUS.register(ClientEvents.class);
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new VisualConfigScreen(parent))
        );
    }

    private static void clientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            DragonAddonRegistry.wasBypassEnabledAtStartup();
            VisualDragonFactory.ensureLoaded();
            VisualConfigManager.load();
            LocalSkinManager.init();
        });
    }
}
