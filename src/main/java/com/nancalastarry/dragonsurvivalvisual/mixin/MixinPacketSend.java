package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import com.nancalastarry.dragonsurvivalvisual.client.gui.VisualDragonEditorScreen;
import com.nancalastarry.dragonsurvivalvisual.client.gui.VisualDragonEmoteScreen;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Intercepts PacketDistributor.sendToServer(CustomPacketPayload, CustomPacketPayload...)
 * (varargs signature in NeoForge 1.21.1).
 * Silently drops DragonSurvival packets when the server does not support DragonSurvival.
 */
@Mixin(value = PacketDistributor.class, remap = false)
public abstract class MixinPacketSend {

    @Inject(
            method = "sendToServer(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;[Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private static void dsv$interceptSendToServer(CustomPacketPayload payload, CustomPacketPayload[] payloads, CallbackInfo ci) {
        try {
            if (!BridgeConfig.ALLOW_VANILLA_SERVERS.get()) {
                return;
            }
            if (!containsDragonSurvivalPayload(payload, payloads)) {
                return;
            }

            boolean shouldDrop = !VisualRenderContext.serverSupportsDragonSurvival();
            if (!shouldDrop && VisualRenderContext.isSingleplayerOrLan()) {
                Minecraft mc = Minecraft.getInstance();
                shouldDrop = mc != null
                        && mc.player != null
                        && VisualRenderContext.shouldRenderAsVisualDragon(mc.player)
                        && (VisualRenderContext.isInVisualScope()
                            || mc.screen instanceof VisualDragonEditorScreen
                            || mc.screen instanceof VisualDragonEmoteScreen);
            }
            if (shouldDrop) {
                ci.cancel();
            }
        } catch (Exception e) {
            DragonSurvivalVisual.LOGGER.warn("Error in sendToServer intercept", e);
        }
    }

    private static boolean containsDragonSurvivalPayload(CustomPacketPayload first, CustomPacketPayload[] extra) {
        if (isDragonSurvivalPayload(first)) {
            return true;
        }
        if (extra != null) {
            for (CustomPacketPayload p : extra) {
                if (isDragonSurvivalPayload(p)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isDragonSurvivalPayload(CustomPacketPayload payload) {
        return payload != null
                && payload.type() != null
                && payload.type().id() != null
                && "dragonsurvival".equals(payload.type().id().getNamespace());
    }
}
