package com.nancalastarry.dragonsurvivalvisual;

import com.mojang.logging.LogUtils;
import com.nancalastarry.dragonsurvivalvisual.client.ClientInit;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

@Mod(DragonSurvivalVisual.MODID)
public class DragonSurvivalVisual {
    public static final String MODID = "dragonsurvivalvisual";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DragonSurvivalVisual() {
        if (FMLEnvironment.dist == Dist.DEDICATED_SERVER) {
            LOGGER.warn("DragonSurvival Visual is a client-only mod and is not supported on dedicated servers. Skipping initialization; you can safely remove it from the server mods folder.");
            return;
        }

        ClientInit.init();
    }
}
