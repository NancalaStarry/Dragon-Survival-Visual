package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Renders the local player's visual 3D dragon body and animations in first person
 * when "renderInFirstPerson" is enabled (DragonSurvival automatically hides neck/head).
 */
@Mixin(LevelRenderer.class)
public abstract class MixinLevelRenderer {

    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Shadow
    protected abstract void renderEntity(
            Entity entity,
            double camX,
            double camY,
            double camZ,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource);

    @Inject(
            method = "renderLevel",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/LevelRenderer;checkPoseStack(Lcom/mojang/blaze3d/vertex/PoseStack;)V",
                    ordinal = 0,
                    shift = At.Shift.BEFORE
            )
    )
    private void dsv$renderVisualDragonFirstPerson(
            DeltaTracker deltaTracker,
            boolean renderBlockOutline,
            Camera camera,
            GameRenderer gameRenderer,
            LightTexture lightTexture,
            Matrix4f frustumMatrix,
            Matrix4f projectionMatrix,
            CallbackInfo ci,
            @Local PoseStack poseStack) {
        if (!VisualRenderContext.isVisualModeSupportedOnCurrentServer()
                || !VisualConfigManager.get().renderInFirstPerson
                || camera.isDetached()
                || !(camera.getEntity() instanceof Player player)
                || !VisualRenderContext.shouldRenderAsVisualDragon(player)) {
            return;
        }

        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        boolean prevHitBoxes = dispatcher.shouldRenderHitBoxes();
        Vec3 camPos = camera.getPosition();

        dispatcher.setRenderHitBoxes(false);
        VisualRenderContext.pushScope();
        try {
            this.renderEntity(
                    player,
                    camPos.x(),
                    camPos.y(),
                    camPos.z(),
                    deltaTracker.getGameTimeDeltaPartialTick(false),
                    poseStack,
                    this.renderBuffers.bufferSource()
            );
        } finally {
            VisualRenderContext.popScope();
            dispatcher.setRenderHitBoxes(prevHitBoxes);
        }
    }
}
