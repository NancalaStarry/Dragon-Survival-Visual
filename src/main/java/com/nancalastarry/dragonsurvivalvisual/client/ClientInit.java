package com.nancalastarry.dragonsurvivalvisual.client;

import com.nancalastarry.dragonsurvivalvisual.client.gui.VisualConfigScreen;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only initialization entrypoint separated from the main @Mod class so
 * dedicated servers never touch client-only classes during classloading.
 */
public final class ClientInit {
    private ClientInit() {
    }

    public static void init(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.CLIENT, BridgeConfig.SPEC);
        modEventBus.addListener(ClientInit::clientSetup);
        modEventBus.addListener(ClientEvents::onRegisterKeyMappings);
        NeoForge.EVENT_BUS.register(ClientEvents.class);
        modContainer.registerExtensionPoint(
                IConfigScreenFactory.class,
                (container, parent) -> new VisualConfigScreen(parent)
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
