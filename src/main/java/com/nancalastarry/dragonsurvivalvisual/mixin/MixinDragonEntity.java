package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.common.entity.DragonEntity;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Ensures DragonEntity.dragonSurvival$getScale() reads the visual dragon scale during render scopes.
 */
@Mixin(value = DragonEntity.class, remap = false)
public abstract class MixinDragonEntity {

    @Inject(method = "dragonSurvival$getScale", at = @At("HEAD"), remap = false)
    private void dsv$enterGetScale(CallbackInfoReturnable<Float> cir) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.pushScope();
        }
    }

    @Inject(method = "dragonSurvival$getScale", at = @At("RETURN"), remap = false)
    private void dsv$exitGetScale(CallbackInfoReturnable<Float> cir) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.popScope();
        }
    }
}
