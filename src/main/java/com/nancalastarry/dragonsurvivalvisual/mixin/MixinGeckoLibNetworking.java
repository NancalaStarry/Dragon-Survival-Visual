package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes GeckoLib 5.5.2's network channels optional so clients can join
 * vanilla / non-GeckoLib servers without being disconnected.
 */
@Pseudo
@Mixin(targets = "com.geckolib.network.GeckoLibNetworkingNeoForge", remap = false)
public abstract class MixinGeckoLibNetworking {

    @Shadow
    private static PayloadRegistrar registrar;

    @Inject(method = "registerPacketInternal", at = @At("HEAD"), remap = false)
    private void dsv$makeGeckoLibRegistrarOptional(CallbackInfo ci) {
        boolean allowVanilla;
        try {
            allowVanilla = BridgeConfig.ALLOW_VANILLA_SERVERS.get();
        } catch (Exception ignored) {
            allowVanilla = true;
        }
        if (allowVanilla && registrar != null) {
            registrar = registrar.optional();
        }
    }
}
