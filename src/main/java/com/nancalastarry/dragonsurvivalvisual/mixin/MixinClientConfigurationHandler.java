package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Safety net that cancels Connection.disconnect when the disconnect reason is caused
 * solely by missing dragonsurvival DataMaps on a non-DragonSurvival server.
 */
@Mixin(Connection.class)
public abstract class MixinClientConfigurationHandler {

    @Inject(method = "disconnect(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"), cancellable = true)
    private void onDisconnectComponent(Component reason, CallbackInfo ci) {
        if (shouldBypassDisconnect(reason.getString())) {
            ci.cancel();
        }
    }

    @Inject(method = "disconnect(Lnet/minecraft/network/DisconnectionDetails;)V", at = @At("HEAD"), cancellable = true)
    private void onDisconnectDetails(DisconnectionDetails details, CallbackInfo ci) {
        try {
            String reasonStr = details.reason().getString();
            if (shouldBypassDisconnect(reasonStr)) {
                ci.cancel();
            }
        } catch (Exception e) {
            DragonSurvivalVisual.LOGGER.warn("Error in disconnect details bypass check", e);
        }
    }

    private static boolean shouldBypassDisconnect(String reasonStr) {
        try {
            boolean shouldBypass;
            try {
                shouldBypass = BridgeConfig.BYPASS_REGISTRY_CHECK.get();
            } catch (Exception configEx) {
                shouldBypass = true;
            }

            if (!shouldBypass || !reasonStr.contains("dragonsurvival:")) {
                return false;
            }

            boolean isDragonSurvivalDataMapIssue =
                    reasonStr.contains("dragonsurvival:diet_entries") ||
                    reasonStr.contains("dragonsurvival:body_icons") ||
                    reasonStr.contains("dragonsurvival:stage_resources") ||
                    reasonStr.contains("dragonsurvival:dragon_beacon_data") ||
                    reasonStr.contains("dragonsurvival:end_platforms");

            if (!isDragonSurvivalDataMapIssue) {
                return false;
            }

            String cleaned = reasonStr.replaceAll("dragonsurvival:[a-z_]+", "");
            boolean hasOtherModDataMaps = false;
            String[] tokens = cleaned.split("[\\s,()]+");
            for (String token : tokens) {
                if (token.matches("[a-z][a-z0-9_]*:[a-z][a-z0-9_]*") &&
                        !token.startsWith("minecraft:") &&
                        !token.startsWith("neoforge:")) {
                    hasOtherModDataMaps = true;
                    break;
                }
            }

            if (!hasOtherModDataMaps) {
                return true;
            }
        } catch (Exception e) {
            DragonSurvivalVisual.LOGGER.warn("Error in disconnect bypass check", e);
        }
        return false;
    }
}
