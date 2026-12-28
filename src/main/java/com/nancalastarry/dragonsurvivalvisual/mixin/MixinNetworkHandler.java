package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "by.dragonsurvivalteam.dragonsurvival.network.NetworkHandler", remap = false)
public abstract class MixinNetworkHandler {

    /**
     * 拦截龙之生存网络处理器对 event.registrar(String) 的调用。
     * 在调用返回后立即应用 .optional()，使所有注册的网络包都是可选的。
     */
    @Redirect(
            method = "register",
            at = @At(value = "INVOKE",
                    target = "Lnet/neoforged/neoforge/network/event/RegisterPayloadHandlersEvent;registrar(Ljava/lang/String;)Lnet/neoforged/neoforge/network/registration/PayloadRegistrar;"),
            remap = false
    )
    private static PayloadRegistrar redirectRegistrar(RegisterPayloadHandlersEvent event, String version) {
        if (!BridgeConfig.ALLOW_VANILLA_SERVERS.get()) {
            return event.registrar(version);
        }

        return event.registrar(version).optional();
    }
}