package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.models.DragonModel;
import by.dragonsurvivalteam.dragonsurvival.client.skins.DragonSkins;
import by.dragonsurvivalteam.dragonsurvival.client.util.RenderingUtils;
import by.dragonsurvivalteam.dragonsurvival.common.codecs.StageResources;
import by.dragonsurvivalteam.dragonsurvival.common.entity.DragonEntity;
import com.nancalastarry.dragonsurvivalvisual.client.LocalSkinManager;
import com.nancalastarry.dragonsurvivalvisual.client.OnlineSkinRegistry;
import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonStateHandler;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import com.nancalastarry.dragonsurvivalvisual.config.VisualProfile;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Selects the configured visual skin (DEFAULT / EDITOR_SLOT / ONLINE / LOCAL_PNG) for players
 * rendered in VisualRenderContext scope, while respecting DragonModel.overrideTexture for armor layers.
 */
@Mixin(value = DragonModel.class, remap = false)
public abstract class MixinDragonModel {

    @Shadow
    private ResourceLocation overrideTexture;

    @Inject(
            method = "getTextureResource(Lby/dragonsurvivalteam/dragonsurvival/common/entity/DragonEntity;)Lnet/minecraft/resources/ResourceLocation;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void dsv$overrideTextureResource(DragonEntity animatable, CallbackInfoReturnable<ResourceLocation> cir) {
        if (this.overrideTexture != null && RenderingUtils.hasTexture(this.overrideTexture)) {
            return;
        }
        if (!VisualRenderContext.isInVisualScope() || animatable == null) {
            return;
        }
        Player player = animatable.getPlayer();
        if (player == null || !VisualRenderContext.shouldRenderAsVisualDragon(player)) {
            return;
        }

        VisualDragonStateHandler handler = VisualRenderContext.getVisualHandler(player);
        VisualProfile.PlayerVisualProfile profile = handler.getProfile();

        switch (profile.skinSource) {
            case EDITOR_SLOT -> {
                if (handler.hasEditorSlotCustomization()) {
                    // Let DragonSurvival compile and return the native dynamic editor texture.
                    return;
                }
            }
            case LOCAL_PNG -> {
                ResourceLocation localTex = LocalSkinManager.getSkinTexture(profile.localSkinFile);
                if (localTex != null) {
                    cir.setReturnValue(localTex);
                    return;
                }
            }
            case ONLINE -> {
                if (!OnlineSkinRegistry.isRefreshing() && OnlineSkinRegistry.getIndexedSkinCount() > 0) {
                    String queryName = VisualConfigManager.getOnlineQueryName(player);
                    if (!queryName.isEmpty()) {
                        try {
                            ResourceLocation onlineTex = DragonSkins.getPlayerSkin(queryName, handler.stageKey());
                            if (onlineTex != null && RenderingUtils.hasTexture(onlineTex)) {
                                cir.setReturnValue(onlineTex);
                                return;
                            }
                        } catch (Exception ignored) {
                            // Fall through to default skin
                        }
                    }
                }
            }
            case DEFAULT -> {
                // Fall through to default skin
            }
        }

        cir.setReturnValue(StageResources.getDefaultSkin(handler.species(), handler.stageKey(), false));
    }
}
