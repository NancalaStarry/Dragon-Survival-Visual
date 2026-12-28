package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.render.entity.dragon.DragonGlowLayerRenderer;
import by.dragonsurvivalteam.dragonsurvival.client.render.entity.dragon.DragonRenderer;
import by.dragonsurvivalteam.dragonsurvival.client.skins.DragonSkins;
import by.dragonsurvivalteam.dragonsurvival.common.entity.DragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.nancalastarry.dragonsurvivalvisual.client.LocalSkinManager;
import com.nancalastarry.dragonsurvivalvisual.client.OnlineSkinRegistry;
import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonStateHandler;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import com.nancalastarry.dragonsurvivalvisual.config.VisualProfile;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Controls the glow layer for visual-mode dragons so:
 * - disabling enableGlow cancels glow cleanly,
 * - LOCAL_PNG only glows if a matching *_glow.png exists (no default glow bleed),
 * - ONLINE queries online glow textures strictly for the player's own profile name.
 */
@Mixin(value = DragonGlowLayerRenderer.class, remap = false)
public abstract class MixinDragonGlowLayerRenderer {

    @Shadow
    private GeoEntityRenderer<DragonEntity> renderer;

    @Unique
    private static final ThreadLocal<ResourceLocation> dsv$savedGlow = new ThreadLocal<>();

    @Unique
    private static final ThreadLocal<Boolean> dsv$didSaveGlow = ThreadLocal.withInitial(() -> Boolean.FALSE);

    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lby/dragonsurvivalteam/dragonsurvival/common/entity/DragonEntity;Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;FII)V",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void dsv$beforeRenderGlow(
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
        if (!(this.renderer instanceof DragonRenderer dragonRenderer)) {
            return;
        }

        VisualDragonStateHandler handler = VisualRenderContext.getVisualHandler(player);
        VisualProfile.PlayerVisualProfile profile = handler.getProfile();

        if (!profile.enableGlow) {
            ci.cancel();
            return;
        }

        if (profile.skinSource == VisualProfile.SkinSource.EDITOR_SLOT && handler.hasEditorSlotCustomization()) {
            // Allow DragonSurvival's native dynamic glow texture to render.
            return;
        }

        if (profile.skinSource == VisualProfile.SkinSource.LOCAL_PNG) {
            ResourceLocation localGlow = LocalSkinManager.getGlowTexture(profile.localSkinFile);
            if (localGlow == null) {
                ci.cancel();
                return;
            }
            dsv$savedGlow.set(dragonRenderer.glowTexture);
            dsv$didSaveGlow.set(Boolean.TRUE);
            dragonRenderer.glowTexture = localGlow;
        } else if (profile.skinSource == VisualProfile.SkinSource.ONLINE) {
            if (!OnlineSkinRegistry.isRefreshing() && OnlineSkinRegistry.getIndexedSkinCount() > 0) {
                String queryName = VisualConfigManager.getOnlineQueryName(player);
                if (!queryName.isEmpty()) {
                    try {
                        ResourceLocation onlineGlow = DragonSkins.getPlayerGlow(queryName, handler.stageKey());
                        if (onlineGlow != null) {
                            dsv$savedGlow.set(dragonRenderer.glowTexture);
                            dsv$didSaveGlow.set(Boolean.TRUE);
                            dragonRenderer.glowTexture = onlineGlow;
                        }
                    } catch (Exception ignored) {
                        // Leave default glow behavior if online glow lookup fails
                    }
                }
            }
        }
    }

    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lby/dragonsurvivalteam/dragonsurvival/common/entity/DragonEntity;Lsoftware/bernie/geckolib/cache/object/BakedGeoModel;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;FII)V",
            at = @At("RETURN"),
            remap = false
    )
    private void dsv$afterRenderGlow(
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
        if (Boolean.TRUE.equals(dsv$didSaveGlow.get()) && this.renderer instanceof DragonRenderer dragonRenderer) {
            dragonRenderer.glowTexture = dsv$savedGlow.get();
            dsv$savedGlow.remove();
            dsv$didSaveGlow.set(Boolean.FALSE);
        }
    }
}
