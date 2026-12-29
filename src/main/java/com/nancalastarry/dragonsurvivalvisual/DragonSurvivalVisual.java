package com.nancalastarry.dragonsurvivalvisual;

import com.mojang.logging.LogUtils;
import com.nancalastarry.dragonsurvivalvisual.client.ClientInit;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLLoader;
import org.slf4j.Logger;

@Mod(DragonSurvivalVisual.MODID)
public class DragonSurvivalVisual {
    public static final String MODID = "dragonsurvivalvisual";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DragonSurvivalVisual(IEventBus modEventBus, ModContainer modContainer) {
        if (FMLLoader.getCurrent().getDist().isDedicatedServer()) {
            LOGGER.warn("DragonSurvival Visual is a client-only mod and is not supported on dedicated servers. Skipping initialization; you can safely remove it from the server mods folder.");
            return;
        }

        ClientInit.init(modEventBus, modContainer);
    }
}
