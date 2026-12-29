package com.nancalastarry.dragonsurvivalvisual.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class BridgeConfig {
    public static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ALLOW_VANILLA_SERVERS;
    public static final ModConfigSpec.BooleanValue BYPASS_REGISTRY_CHECK;
    public static final ModConfigSpec.BooleanValue EXPERIMENTAL_BYPASS_ADDON_CHANNELS;

    static {
        BUILDER.push("Client Settings");

        ALLOW_VANILLA_SERVERS = BUILDER
                .comment("Allow connecting to servers without DragonSurvival mod")
                .define("allowVanillaServers", true);

        BYPASS_REGISTRY_CHECK = BUILDER
                .comment("Bypass DragonSurvival data map sync requirements on non-DragonSurvival servers")
                .define("bypassRegistryCheck", true);

        EXPERIMENTAL_BYPASS_ADDON_CHANNELS = BUILDER
                .comment(
                        "EXPERIMENTAL (Default: false): Marks network channels and DataMaps of third-party mods",
                        "that depend on Dragon Survival as optional, and silently drops their outgoing",
                        "client-to-server packets when the server does not advertise those channels.",
                        "Requires restarting Minecraft after changing.",
                        "WARNING: Enabling this may cause client-side issues with third-party addons that expect",
                        "a server counterpart. If issues occur, disable this option — do NOT report them to the",
                        "original addon authors."
                )
                .define("experimentalBypassDragonAddonChannels", false);

        BUILDER.pop();
        SPEC = BUILDER.build();
    }
}
