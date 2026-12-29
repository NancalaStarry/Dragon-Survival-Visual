package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.models.DragonModel;
import by.dragonsurvivalteam.dragonsurvival.client.render.entity.dragon.DragonRenderer;
import by.dragonsurvivalteam.dragonsurvival.client.skins.DragonSkins;
import by.dragonsurvivalteam.dragonsurvival.client.util.RenderingUtils;
import by.dragonsurvivalteam.dragonsurvival.common.codecs.StageResources;
import com.geckolib.renderer.base.GeoRenderState;
import com.nancalastarry.dragonsurvivalvisual.client.LocalSkinManager;
import com.nancalastarry.dragonsurvivalvisual.client.OnlineSkinRegistry;
import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonStateHandler;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import com.nancalastarry.dragonsurvivalvisual.config.VisualProfile;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Selects the configured visual skin (DEFAULT / EDITOR_SLOT / ONLINE / LOCAL_PNG) for players
 * rendered in VisualRenderContext scope (DS 26.1 / GeckoLib 5).
 */
@Mixin(value = DragonModel.class, remap = false)
public abstract class MixinDragonModel {

    @Inject(
            method = "getTextureResource(Lcom/geckolib/renderer/base/GeoRenderState;)Lnet/minecraft/resources/Identifier;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void dsv$overrideTextureResource(GeoRenderState renderState, CallbackInfoReturnable<Identifier> cir) {
        if (renderState == null) {
            return;
        }
        DragonRenderer.DragonRenderData renderData = renderState.getGeckolibData(DragonRenderer.DRAGON_RENDER_DATA);
        if (renderData == null) {
            return;
        }
        if (renderData.textureOverride() != null && RenderingUtils.hasTexture(renderData.textureOverride())) {
            return;
        }
        if (!(renderData.handler() instanceof VisualDragonStateHandler handler)) {
            return;
        }

        VisualProfile.PlayerVisualProfile profile = handler.getProfile();
        switch (profile.skinSource) {
            case EDITOR_SLOT -> {
                if (handler.hasEditorSlotCustomization()) {
                    // Let DragonSurvival generate and return the dynamic editor texture.
                    return;
                }
            }
            case LOCAL_PNG -> {
                Identifier localTex = LocalSkinManager.getSkinTexture(profile.localSkinFile);
                if (localTex != null) {
                    cir.setReturnValue(localTex);
                    return;
                }
            }
            case ONLINE -> {
                Player player = renderData.texturePlayer() != null ? renderData.texturePlayer() : renderData.player();
                if (player != null && !OnlineSkinRegistry.isRefreshing() && OnlineSkinRegistry.getIndexedSkinCount() > 0) {
                    String queryName = VisualConfigManager.getOnlineQueryName(player);
                    if (!queryName.isEmpty()) {
                        try {
                            Identifier onlineTex = DragonSkins.getPlayerSkin(queryName, handler.stageKey());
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
