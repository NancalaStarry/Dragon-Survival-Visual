package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Wraps InventoryScreen.renderEntityInInventory in VisualRenderContext scope
 * with priority 900 so it runs before DragonSurvival's InventoryScreenMixin (priority 1000).
 */
@Mixin(value = InventoryScreen.class, priority = 900)
public abstract class MixinInventoryScreen {

    @Inject(
            method = "renderEntityInInventory(Lnet/minecraft/client/gui/GuiGraphics;IIILorg/joml/Quaternionf;Lorg/joml/Quaternionf;Lnet/minecraft/world/entity/LivingEntity;)V",
            at = @At("HEAD")
    )
    private static void dsv$enterInventoryRender(
            GuiGraphics guiGraphics,
            int x,
            int y,
            int scale,
            Quaternionf pose,
            Quaternionf cameraOrientation,
            LivingEntity entity,
            CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.pushScope();
        }
    }

    @Inject(
            method = "renderEntityInInventory(Lnet/minecraft/client/gui/GuiGraphics;IIILorg/joml/Quaternionf;Lorg/joml/Quaternionf;Lnet/minecraft/world/entity/LivingEntity;)V",
            at = @At("RETURN")
    )
    private static void dsv$exitInventoryRender(
            GuiGraphics guiGraphics,
            int x,
            int y,
            int scale,
            Quaternionf pose,
            Quaternionf cameraOrientation,
            LivingEntity entity,
            CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.popScope();
        }
    }
}
