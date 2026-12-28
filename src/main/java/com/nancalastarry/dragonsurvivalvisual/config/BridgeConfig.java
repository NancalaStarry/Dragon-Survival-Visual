package com.nancalastarry.dragonsurvivalvisual.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class BridgeConfig {
    public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ALLOW_VANILLA_SERVERS;
    public static final ForgeConfigSpec.BooleanValue BYPASS_REGISTRY_CHECK;

    static {
        BUILDER.push("Client Settings");

        ALLOW_VANILLA_SERVERS = BUILDER
                .comment("Allow connecting to servers without DragonSurvival mod")
                .define("allowVanillaServers", true);

        BYPASS_REGISTRY_CHECK = BUILDER
                .comment("Bypass DragonSurvival data map sync requirements on non-DragonSurvival servers")
                .define("bypassRegistryCheck", true);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }
}
