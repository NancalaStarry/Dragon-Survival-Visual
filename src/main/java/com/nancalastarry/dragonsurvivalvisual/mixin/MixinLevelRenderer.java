package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.util.RenderingUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Renders the local player's visual 3D dragon body and animations in first person
 * when "renderInFirstPerson" is enabled (MC 26.1.2 submitEntities pipeline).
 */
@Mixin(LevelRenderer.class)
public abstract class MixinLevelRenderer {

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private EntityRenderDispatcher entityRenderDispatcher;

    @Inject(method = "submitEntities", at = @At("TAIL"))
    private void dsv$submitFirstPersonVisualDragon(
            PoseStack poseStack,
            LevelRenderState levelRenderState,
            SubmitNodeCollector output,
            CallbackInfo ci) {
        if (!VisualRenderContext.isVisualModeSupportedOnCurrentServer()
                || !VisualConfigManager.get().renderInFirstPerson
                || minecraft == null
                || minecraft.level == null
                || minecraft.gameRenderer.getMainCamera().isDetached()) {
            return;
        }
        Entity cameraEntity = minecraft.getCameraEntity();
        if (!(cameraEntity instanceof Player player)
                || !VisualRenderContext.shouldRenderAsVisualDragon(player)
                || !RenderingUtils.isFirstPerson(player)) {
            return;
        }

        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(!minecraft.level.tickRateManager().isEntityFrozen(player));
        Vec3 cameraPos = levelRenderState.cameraRenderState.pos;

        VisualRenderContext.pushScope();
        try {
            EntityRenderState state = entityRenderDispatcher.extractEntity(player, partialTick);
            if (!levelRenderState.haveGlowingEntities) {
                state.outlineColor = 0;
            }
            entityRenderDispatcher.submit(
                    state,
                    levelRenderState.cameraRenderState,
                    state.x - cameraPos.x(),
                    state.y - cameraPos.y(),
                    state.z - cameraPos.z(),
                    poseStack,
                    output
            );
        } finally {
            VisualRenderContext.popScope();
        }
    }
}
