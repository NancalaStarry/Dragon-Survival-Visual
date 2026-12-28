package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.gui.screens.DragonEmoteScreen;
import by.dragonsurvivalteam.dragonsurvival.client.render.ClientDragonRenderer;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Enables DragonSurvival's emote hotkeys and playback inside visual-mode scopes
 * without altering the player's real state.
 */
@Mixin(value = DragonEmoteScreen.class, remap = false)
public abstract class MixinDragonEmoteScreen {

    @Unique
    private static final ThreadLocal<Boolean> dsv$pushedOnKey = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Unique
    private static final ThreadLocal<Boolean> dsv$pushedPlayEmote = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "onKey(I)V", at = @At("HEAD"), remap = false)
    private static void dsv$enterOnKey(int keyCode, CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.pushScope();
            dsv$pushedOnKey.set(Boolean.TRUE);
        }
    }

    @Inject(method = "onKey(I)V", at = @At("RETURN"), remap = false)
    private static void dsv$exitOnKey(int keyCode, CallbackInfo ci) {
        if (Boolean.TRUE.equals(dsv$pushedOnKey.get())) {
            dsv$pushedOnKey.set(Boolean.FALSE);
            VisualRenderContext.popScope();
        }
    }

    @Inject(method = "playEmote(Ljava/lang/String;)V", at = @At("HEAD"), remap = false)
    private static void dsv$enterPlayEmote(String key, CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.pushScope();
            dsv$pushedPlayEmote.set(Boolean.TRUE);
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.player != null && VisualRenderContext.shouldRenderAsVisualDragon(mc.player)) {
                ClientDragonRenderer.getOrCreateDragon(mc.player);
            }
        }
    }

    @Inject(method = "playEmote(Ljava/lang/String;)V", at = @At("RETURN"), remap = false)
    private static void dsv$exitPlayEmote(String key, CallbackInfo ci) {
        if (Boolean.TRUE.equals(dsv$pushedPlayEmote.get())) {
            dsv$pushedPlayEmote.set(Boolean.FALSE);
            VisualRenderContext.popScope();
        }
    }
}
