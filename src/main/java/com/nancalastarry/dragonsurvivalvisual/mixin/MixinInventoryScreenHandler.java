package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.gui.screens.InventoryScreenHandler;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.widget.ExtendedButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides DragonSurvival's "打开龙之祭坛" button inside the vanilla E-key inventory screen
 * when on a vanilla server or when in visual-only human preview mode.
 */
@Mixin(value = InventoryScreenHandler.class, remap = false)
public abstract class MixinInventoryScreenHandler {

    @Shadow
    private static ExtendedButton altarOpenButton;

    @Unique
    private static boolean dsv$shouldHideAltarButton() {
        return !VisualRenderContext.serverSupportsDragonSurvival();
    }

    @Inject(method = "addCraftingButton", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dsv$suppressAltarButton(ScreenEvent.Init.Post event, CallbackInfo ci) {
        if (dsv$shouldHideAltarButton()) {
            altarOpenButton = null;
            ci.cancel();
        }
    }

    @Inject(method = "hideOrShowAltarButton", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dsv$keepAltarButtonHidden(ScreenEvent.Render.Pre event, CallbackInfo ci) {
        if (dsv$shouldHideAltarButton()) {
            if (altarOpenButton != null) {
                altarOpenButton.visible = false;
            }
            ci.cancel();
        }
    }
}
