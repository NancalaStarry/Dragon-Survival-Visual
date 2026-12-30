package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.skin_editor_system.DragonEditorHandler;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ensures DragonEditorHandler compiles GPU skin textures for EDITOR_SLOT visual dragons
 * during per-tick skin texture preparation.
 */
@Mixin(value = DragonEditorHandler.class, remap = false)
public abstract class MixinDragonEditorHandler {

    @Unique
    private static final ThreadLocal<Boolean> dsv$pushedPurge = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "purgeUnusedSkinTextures", at = @At("HEAD"), remap = false)
    private static void dsv$enterPurge(TickEvent.ClientTickEvent event, CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.pushScope();
            dsv$pushedPurge.set(Boolean.TRUE);
        }
    }

    @Inject(method = "purgeUnusedSkinTextures", at = @At("RETURN"), remap = false)
    private static void dsv$exitPurge(TickEvent.ClientTickEvent event, CallbackInfo ci) {
        if (Boolean.TRUE.equals(dsv$pushedPurge.get())) {
            dsv$pushedPurge.set(Boolean.FALSE);
            VisualRenderContext.popScope();
        }
    }
}
