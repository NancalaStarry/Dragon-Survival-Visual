package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.network.NetworkHandler;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Makes DragonSurvival's Forge SimpleChannel accept ABSENT/VANILLA server versions
 * so clients with DragonSurvival installed can join vanilla/non-DragonSurvival servers.
 */
@Mixin(value = NetworkHandler.class, remap = false)
public abstract class MixinNetworkHandler {

    @Redirect(
            method = "<clinit>",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraftforge/network/NetworkRegistry;newSimpleChannel(Lnet/minecraft/resources/ResourceLocation;Ljava/util/function/Supplier;Ljava/util/function/Predicate;Ljava/util/function/Predicate;)Lnet/minecraftforge/network/simple/SimpleChannel;"
            ),
            remap = false
    )
    private static SimpleChannel dsv$makeChannelOptional(
            ResourceLocation name,
            Supplier<String> networkProtocolVersion,
            Predicate<String> clientAcceptedVersions,
            Predicate<String> serverAcceptedVersions) {
        Predicate<String> wrappedClient = version -> {
            if (dsv$shouldAllowVanilla() && (NetworkRegistry.ABSENT.version().equals(version) || NetworkRegistry.ACCEPTVANILLA.equals(version))) {
                return true;
            }
            return clientAcceptedVersions.test(version);
        };
        Predicate<String> wrappedServer = version -> {
            if (dsv$shouldAllowVanilla() && (NetworkRegistry.ABSENT.version().equals(version) || NetworkRegistry.ACCEPTVANILLA.equals(version))) {
                return true;
            }
            return serverAcceptedVersions.test(version);
        };
        return NetworkRegistry.newSimpleChannel(name, networkProtocolVersion, wrappedClient, wrappedServer);
    }

    private static boolean dsv$shouldAllowVanilla() {
        try {
            return BridgeConfig.ALLOW_VANILLA_SERVERS.get();
        } catch (Throwable ignored) {
            return true;
        }
    }
}
