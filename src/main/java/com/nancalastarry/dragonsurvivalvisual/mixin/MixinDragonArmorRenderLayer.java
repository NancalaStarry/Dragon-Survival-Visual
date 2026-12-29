package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.render.entity.dragon.DragonArmorRenderLayer;
import by.dragonsurvivalteam.dragonsurvival.client.render.entity.dragon.DragonRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonStateHandler;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ensures DragonArmorRenderLayer resolves VisualDragonStateHandler during both
 * per-frame armor texture preparation and deferred GeckoLib 5 render submission.
 */
@Mixin(value = DragonArmorRenderLayer.class, remap = false)
public abstract class MixinDragonArmorRenderLayer {

    @Unique
    private static final ThreadLocal<Boolean> dsv$pushedPurge = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Unique
    private static final ThreadLocal<Boolean> dsv$pushedSubmit = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "purgeUnusedArmorTextures", at = @At("HEAD"), remap = false)
    private static void dsv$enterPurge(RenderFrameEvent.Pre event, CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.pushScope();
            dsv$pushedPurge.set(Boolean.TRUE);
        }
    }

    @Inject(method = "purgeUnusedArmorTextures", at = @At("RETURN"), remap = false)
    private static void dsv$exitPurge(RenderFrameEvent.Pre event, CallbackInfo ci) {
        if (Boolean.TRUE.equals(dsv$pushedPurge.get())) {
            dsv$pushedPurge.set(Boolean.FALSE);
            VisualRenderContext.popScope();
        }
    }

    @Inject(method = "submitRenderTask", at = @At("HEAD"), remap = false)
    private void dsv$enterSubmit(RenderPassInfo<?> renderPassInfo, SubmitNodeCollector renderTasks, CallbackInfo ci) {
        if (renderPassInfo == null) {
            return;
        }
        DragonRenderer.DragonRenderData renderData =
                renderPassInfo.renderState().getGeckolibData(DragonRenderer.DRAGON_RENDER_DATA);
        if (renderData != null && renderData.handler() instanceof VisualDragonStateHandler) {
            VisualRenderContext.pushScope();
            dsv$pushedSubmit.set(Boolean.TRUE);
        }
    }

    @Inject(method = "submitRenderTask", at = @At("RETURN"), remap = false)
    private void dsv$exitSubmit(RenderPassInfo<?> renderPassInfo, SubmitNodeCollector renderTasks, CallbackInfo ci) {
        if (Boolean.TRUE.equals(dsv$pushedSubmit.get())) {
            dsv$pushedSubmit.set(Boolean.FALSE);
            VisualRenderContext.popScope();
        }
    }
}
