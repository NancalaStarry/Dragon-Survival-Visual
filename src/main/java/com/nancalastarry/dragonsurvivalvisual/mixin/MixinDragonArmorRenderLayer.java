package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.render.entity.dragon.DragonArmorRenderLayer;
import by.dragonsurvivalteam.dragonsurvival.client.util.RenderingUtils;
import by.dragonsurvivalteam.dragonsurvival.common.entity.DragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/**
 * Fixes the pink-black checkerboard texture on visual-mode dragons:
 * 1. Skips armor layer rendering when a visual dragon has no vanilla armor equipped.
 * 2. Cancels renderArmor if the target texture is missing/unregistered so it never draws a checkerboard.
 */
@Mixin(value = DragonArmorRenderLayer.class, remap = false)
public abstract class MixinDragonArmorRenderLayer {

    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lby/dragonsurvivalteam/dragonsurvival/common/entity/DragonEntity;Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;FII)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void dsv$skipArmorIfEmpty(
            PoseStack poseStack,
            DragonEntity animatable,
            BakedGeoModel bakedModel,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay,
            CallbackInfo ci) {
        if (!VisualRenderContext.isInVisualScope() || animatable == null) {
            return;
        }
        Player player = animatable.getPlayer();
        if (player == null || !VisualRenderContext.shouldRenderAsVisualDragon(player)) {
            return;
        }
        boolean hasArmor = !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                || !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                || !player.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
                || !player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
        if (!hasArmor) {
            ci.cancel();
        }
    }

    @Inject(
            method = "renderArmor",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void dsv$cancelMissingArmorTexture(
            PoseStack poseStack,
            DragonEntity animatable,
            BakedGeoModel bakedModel,
            MultiBufferSource bufferSource,
            float partialTick,
            int packedLight,
            ResourceLocation armorTexture,
            CallbackInfo ci) {
        if (armorTexture == null || !RenderingUtils.hasTexture(armorTexture)) {
            ci.cancel();
        }
    }
}
