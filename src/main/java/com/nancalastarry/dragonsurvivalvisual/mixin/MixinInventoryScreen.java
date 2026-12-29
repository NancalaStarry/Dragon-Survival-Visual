package com.nancalastarry.dragonsurvivalvisual.mixin;

import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Wraps InventoryScreen.extractEntityInInventoryFollowsMouse in VisualRenderContext scope
 * with priority 900 so it runs before DragonSurvival's InventoryScreenMixin (priority 1000).
 */
@Mixin(value = InventoryScreen.class, priority = 900)
public abstract class MixinInventoryScreen {

    @Unique
    private static final ThreadLocal<Boolean> dsv$pushedInventory = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(method = "extractEntityInInventoryFollowsMouse", at = @At("HEAD"))
    private static void dsv$enterInventoryRender(
            GuiGraphicsExtractor graphics,
            int x0,
            int y0,
            int x1,
            int y1,
            int size,
            float offsetY,
            float mouseX,
            float mouseY,
            LivingEntity entity,
            CallbackInfo ci) {
        if (VisualRenderContext.isVisualModeSupportedOnCurrentServer()) {
            VisualRenderContext.pushScope();
            dsv$pushedInventory.set(Boolean.TRUE);
        }
    }

    @Inject(method = "extractEntityInInventoryFollowsMouse", at = @At("RETURN"))
    private static void dsv$exitInventoryRender(
            GuiGraphicsExtractor graphics,
            int x0,
            int y0,
            int x1,
            int y1,
            int size,
            float offsetY,
            float mouseX,
            float mouseY,
            LivingEntity entity,
            CallbackInfo ci) {
        if (Boolean.TRUE.equals(dsv$pushedInventory.get())) {
            dsv$pushedInventory.set(Boolean.FALSE);
            VisualRenderContext.popScope();
        }
    }
}
