package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Optionally hides the vanilla first-person player arm (empty hand & map hands)
 * when rendered as a visual dragon, while preserving held items and animations.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class MixinItemInHandRenderer {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Unique
    private boolean dsv$shouldHideArm() {
        return VisualRenderContext.isVisualModeSupportedOnCurrentServer()
                && VisualConfigManager.get().renderInFirstPerson
                && this.minecraft != null
                && this.minecraft.player != null
                && VisualRenderContext.shouldRenderAsVisualDragon(this.minecraft.player);
    }

    @Inject(method = "renderPlayerArm", at = @At("HEAD"), cancellable = true)
    private void dsv$hideFirstPersonPlayerArm(
            PoseStack poseStack,
            SubmitNodeCollector nodeCollector,
            int packedLight,
            float equippedProgress,
            float swingProgress,
            HumanoidArm side,
            CallbackInfo ci) {
        if (dsv$shouldHideArm()) {
            ci.cancel();
        }
    }

    @Inject(method = "renderMapHand", at = @At("HEAD"), cancellable = true)
    private void dsv$hideFirstPersonMapHand(
            PoseStack poseStack,
            SubmitNodeCollector nodeCollector,
            int packedLight,
            HumanoidArm side,
            CallbackInfo ci) {
        if (dsv$shouldHideArm()) {
            ci.cancel();
        }
    }
}
