package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.client.DragonAddonRegistry;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkInstance;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * When the opt-in experimental config option is enabled, silently drops outgoing
 * client-to-server packets from third-party Dragon Survival addons if the server
 * does not advertise that addon's channel.
 */
@Mixin(value = SimpleChannel.class, remap = false)
public abstract class MixinSimpleChannel {

    @Shadow
    @Final
    private NetworkInstance instance;

    @Inject(method = "sendToServer", at = @At("HEAD"), cancellable = true, remap = false)
    private <MSG> void dsv$dropMissingAddonSendToServer(MSG message, CallbackInfo ci) {
        if (dsv$shouldDropAddonClientToServer()) {
            ci.cancel();
        }
    }

    @Inject(method = "send", at = @At("HEAD"), cancellable = true, remap = false)
    private <MSG> void dsv$dropMissingAddonSend(PacketDistributor.PacketTarget target, MSG message, CallbackInfo ci) {
        if (target != null && target.getDirection() == NetworkDirection.PLAY_TO_SERVER && dsv$shouldDropAddonClientToServer()) {
            ci.cancel();
        }
    }

    @Unique
    private boolean dsv$shouldDropAddonClientToServer() {
        try {
            if (!BridgeConfig.ALLOW_VANILLA_SERVERS.get()) {
                return false;
            }
            if (!DragonAddonRegistry.isExperimentalAddonBypassEnabled()) {
                return false;
            }
            if (this.instance == null
                    || this.instance.getChannelName() == null
                    || !DragonAddonRegistry.isDragonSurvivalAddonNamespace(this.instance.getChannelName().getNamespace())) {
                return false;
            }
            Minecraft mc = Minecraft.getInstance();
            Connection conn = (mc != null && mc.getConnection() != null) ? mc.getConnection().getConnection() : null;
            return conn == null || !this.instance.isRemotePresent(conn);
        } catch (Exception e) {
            DragonSurvivalVisual.LOGGER.warn("Error in SimpleChannel addon packet intercept", e);
            return false;
        }
    }
}
