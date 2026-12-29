package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.nancalastarry.dragonsurvivalvisual.client.DragonAddonRegistry;
import net.minecraft.client.multiplayer.RegistryDataCollector;
import net.minecraft.core.RegistryAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Tracks when client-side default data components are being rebuilt from a
 * remote server's synced dynamic registries (never for singleplayer/memory connections).
 */
@Mixin(RegistryDataCollector.class)
public abstract class MixinRegistryDataCollector {

    @WrapOperation(
            method = "collectGameRegistries",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/RegistryDataCollector;updateComponents(Lnet/minecraft/core/RegistryAccess$Frozen;Z)V"
            )
    )
    private void dsv$guardRemoteUpdateComponents(
            RegistryAccess.Frozen registries,
            boolean updateStaticRegistries,
            Operation<Void> original) {
        if (!updateStaticRegistries) {
            original.call(registries, false);
            return;
        }
        boolean previous = DragonAddonRegistry.isRemoteComponentUpdateActive();
        DragonAddonRegistry.setRemoteComponentUpdateActive(true);
        try {
            original.call(registries, true);
        } finally {
            DragonAddonRegistry.setRemoteComponentUpdateActive(previous);
        }
    }
}
