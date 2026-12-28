package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.util.FakeClientPlayer;
import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateHandler;
import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Returns the visual-only DragonStateHandler ONLY inside VisualRenderContext scopes.
 * Outside render scopes, DragonSurvival's real state is returned untouched so gameplay,
 * hitboxes, physics, HUD, and night vision are never affected.
 */
@Mixin(value = DragonStateProvider.class, remap = false)
public abstract class MixinDragonStateProvider {

    @Inject(method = "getData", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dsv$overrideGetData(Player player, CallbackInfoReturnable<DragonStateHandler> cir) {
        if (!VisualRenderContext.isInVisualScope() || VisualRenderContext.isCheckingRealState()) {
            return;
        }
        if (player == null || player instanceof FakeClientPlayer) {
            return;
        }
        if (VisualRenderContext.shouldRenderAsVisualDragon(player)) {
            cir.setReturnValue(VisualRenderContext.getVisualHandler(player));
        }
    }

    @Inject(method = "isDragon", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dsv$overrideIsDragon(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!VisualRenderContext.isInVisualScope() || VisualRenderContext.isCheckingRealState()) {
            return;
        }
        if (entity instanceof FakeClientPlayer) {
            return;
        }
        if (entity instanceof Player player && VisualRenderContext.shouldRenderAsVisualDragon(player)) {
            cir.setReturnValue(true);
        }
    }
}
