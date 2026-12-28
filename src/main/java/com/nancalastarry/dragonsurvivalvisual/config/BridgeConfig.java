package com.nancalastarry.dragonsurvivalvisual.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class BridgeConfig {
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ALLOW_VANILLA_SERVERS;
    public static final ModConfigSpec.BooleanValue BYPASS_REGISTRY_CHECK;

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
