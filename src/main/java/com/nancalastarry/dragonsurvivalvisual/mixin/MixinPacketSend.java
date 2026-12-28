package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.network.NetworkHandler;
import by.dragonsurvivalteam.dragonsurvival.network.compat.CustomPacketPayload;
import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import com.nancalastarry.dragonsurvivalvisual.client.gui.VisualDragonEditorScreen;
import com.nancalastarry.dragonsurvivalvisual.client.gui.VisualDragonEmoteScreen;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Silently drops DragonSurvival client->server packets when connected to a vanilla/non-DS server
 * or when editing/rendering a visual dragon in singleplayer/LAN.
 */
@Mixin(value = NetworkHandler.class, remap = false)
public abstract class MixinPacketSend {

    @Inject(method = "sendToServer", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dsv$interceptSendToServer(CustomPacketPayload payload, CallbackInfo ci) {
        try {
            if (!BridgeConfig.ALLOW_VANILLA_SERVERS.get()) {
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
}
