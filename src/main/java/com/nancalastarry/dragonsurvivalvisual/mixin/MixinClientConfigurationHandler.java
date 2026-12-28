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
 * Mixin 进 Connection，拦截因缺少注册表数据映射而调用的 disconnect。
 * <p>
 * 在 NeoForge 中，当客户端发现服务器缺少客户端的必需数据映射时，
 * 会通过 connection.disconnect() 断开连接。
 * 这个 Mixin 拦截 disconnect 调用，如果断开原因仅包含 dragonsurvival 的数据映射则跳过。
 * <p>
 * 作为主 Mixin（MixinADMapTypeBuilder 修改 mandatorySync()）的安全网。
 */
@Mixin(Connection.class)
public abstract class MixinClientConfigurationHandler {

    /**
     * 拦截 Connection.disconnect(Component)，
     * 如果断开原因中仅包含 dragonsurvival 数据映射则阻止断开。
     */
    @Inject(method = "disconnect(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"), cancellable = true)
    private void onDisconnectComponent(Component reason, CallbackInfo ci) {
        if (shouldBypassDisconnect(reason.getString())) {
            ci.cancel();
        }
    }

    /**
     * 拦截 Connection.disconnect(DisconnectionDetails)，
     * MC 1.21.1 可能使用这个签名。
     */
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

    /**
     * 判断是否应该绕过断开连接。
     * 仅当断开原因完全是因为 dragonsurvival 数据映射时才绕过。
     */
    private static boolean shouldBypassDisconnect(String reasonStr) {
        try {
            boolean shouldBypass;
            try {
                shouldBypass = BridgeConfig.BYPASS_REGISTRY_CHECK.get();
            } catch (Exception configEx) {
                shouldBypass = true;
            }

            if (!shouldBypass) {
                return false;
            }

            // 检查是否包含 dragonsurvival 数据映射相关的断开原因
            if (!reasonStr.contains("dragonsurvival:")) {
                return false;
            }

            // 进一步检查：确保这是数据映射相关的断开
            boolean isDragonSurvivalDataMapIssue =
                    reasonStr.contains("dragonsurvival:diet_entries") ||
                    reasonStr.contains("dragonsurvival:body_icons") ||
                    reasonStr.contains("dragonsurvival:stage_resources") ||
                    reasonStr.contains("dragonsurvival:dragon_beacon_data") ||
                    reasonStr.contains("dragonsurvival:end_platforms");

            if (!isDragonSurvivalDataMapIssue) {
                return false;
            }

            // 检查是否所有缺失的数据映射都是 dragonsurvival 的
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
