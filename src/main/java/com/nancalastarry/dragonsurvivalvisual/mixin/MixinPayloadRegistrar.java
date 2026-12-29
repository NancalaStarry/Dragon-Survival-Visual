package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.nancalastarry.dragonsurvivalvisual.client.DragonAddonRegistry;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.Optional;

/**
 * When the opt-in experimental config option is enabled, marks network channels
 * belonging to third-party Dragon Survival addons as optional during registration.
 */
@Mixin(value = PayloadRegistrar.class, remap = false)
public abstract class MixinPayloadRegistrar {

    @WrapOperation(
            method = "register",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/neoforged/neoforge/network/registration/NetworkRegistry;register(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;Lnet/minecraft/network/codec/StreamCodec;Lnet/neoforged/neoforge/network/handling/IPayloadHandler;Lnet/neoforged/neoforge/network/handling/IPayloadHandler;Ljava/util/List;Ljava/util/Optional;Ljava/lang/String;Z)V"
            ),
            remap = false
    )
    private <T extends CustomPacketPayload, B extends FriendlyByteBuf> void dsv$optionalAddonChannels(
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super B, T> codec,
            IPayloadHandler<T> clientHandler,
            IPayloadHandler<T> serverHandler,
            List<ConnectionProtocol> protocols,
            Optional<PacketFlow> flow,
            String version,
            boolean optional,
            Operation<Void> original) {
        boolean effectiveOptional = optional;
        if (!effectiveOptional
                && type != null
                && type.id() != null
                && DragonAddonRegistry.isExperimentalAddonBypassEnabled()
                && DragonAddonRegistry.isDragonSurvivalAddonNamespace(type.id().getNamespace())) {
            effectiveOptional = true;
        }
        original.call(type, codec, clientHandler, serverHandler, protocols, flow, version, effectiveOptional);
    }
}
