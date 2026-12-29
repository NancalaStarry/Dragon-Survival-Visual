package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.client.DragonAddonRegistry;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkInstance;
import net.minecraftforge.network.NetworkRegistry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * When the opt-in experimental config option is enabled, allows third-party
 * Dragon Survival addon channels to accept ABSENT/ACCEPTVANILLA server versions.
 */
@Mixin(value = NetworkInstance.class, remap = false)
public abstract class MixinNetworkInstance {

    @Shadow
    @Final
    private ResourceLocation channelName;

    @Inject(method = "tryServerVersionOnClient", at = @At("HEAD"), cancellable = true, remap = false)
    private void dsv$acceptAbsentAddonChannel(String serverVersion, CallbackInfoReturnable<Boolean> cir) {
        if (this.channelName != null
                && (NetworkRegistry.ABSENT.version().equals(serverVersion) || NetworkRegistry.ACCEPTVANILLA.equals(serverVersion))
                && dsv$isAllowVanilla()
                && DragonAddonRegistry.isExperimentalAddonBypassEnabled()
                && DragonAddonRegistry.isDragonSurvivalAddonNamespace(this.channelName.getNamespace())) {
            cir.setReturnValue(true);
        }
    }

    @Unique
    private static boolean dsv$isAllowVanilla() {
        try {
            return BridgeConfig.ALLOW_VANILLA_SERVERS.get();
        } catch (Throwable ignored) {
            return true;
        }
    }
}
