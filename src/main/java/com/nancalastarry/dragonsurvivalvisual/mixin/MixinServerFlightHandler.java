package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.server.handlers.ServerFlightHandler;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Maps vanilla elytra gliding / creative flight to DragonSurvival's flight animation
 * ONLY inside the visual render scope (purely visual, zero physics modification).
 */
@Mixin(value = ServerFlightHandler.class, remap = false)
public abstract class MixinServerFlightHandler {

    @Inject(method = "isFlying", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dsv$visualIsFlying(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!VisualRenderContext.isInVisualScope() || !VisualConfigManager.get().elytraFlightAnimation) {
            return;
        }
        if (player != null && VisualRenderContext.shouldRenderAsVisualDragon(player)) {
            if (player.isFallFlying() || player.getAbilities().flying) {
                cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "isGliding", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dsv$visualIsGliding(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (!VisualRenderContext.isInVisualScope() || !VisualConfigManager.get().elytraFlightAnimation) {
            return;
        }
        if (player != null && VisualRenderContext.shouldRenderAsVisualDragon(player)) {
            if (player.isFallFlying()) {
                cir.setReturnValue(true);
            }
        }
    }
}
