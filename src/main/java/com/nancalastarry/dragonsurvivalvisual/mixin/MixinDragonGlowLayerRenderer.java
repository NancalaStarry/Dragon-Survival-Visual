package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.client.render.entity.dragon.DragonGlowLayerRenderer;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Controls the glow layer for visual-mode dragons in DS 26.1 / GeckoLib 5.
 */
@Mixin(value = DragonGlowLayerRenderer.class, remap = false)
public abstract class MixinDragonGlowLayerRenderer {

    @Inject(
            method = "getGlowTexture(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Lnet/minecraft/resources/Identifier;",
            at = @At("HEAD"),
            cancellable = true,
            remap = false
    )
    private void dsv$overrideGlowTexture(LivingEntityRenderState renderState, CallbackInfoReturnable<Identifier> cir) {
        if (!(renderState instanceof GeoRenderState geoRenderState)) {
            return;
        }
        DragonRenderer.DragonRenderData renderData = geoRenderState.getGeckolibData(DragonRenderer.DRAGON_RENDER_DATA);
        if (renderData == null || !(renderData.handler() instanceof VisualDragonStateHandler handler)) {
            return;
        }

        VisualProfile.PlayerVisualProfile profile = handler.getProfile();
        if (!profile.enableGlow) {
            cir.setReturnValue(null);
            return;
        }

        if (profile.skinSource == VisualProfile.SkinSource.EDITOR_SLOT && handler.hasEditorSlotCustomization()) {
            return;
        }

        if (profile.skinSource == VisualProfile.SkinSource.LOCAL_PNG) {
            Identifier localGlow = LocalSkinManager.getGlowTexture(profile.localSkinFile);
            cir.setReturnValue(localGlow != null && RenderingUtils.hasTexture(localGlow) ? localGlow : null);
            return;
        }

        if (profile.skinSource == VisualProfile.SkinSource.ONLINE) {
            Player player = renderData.texturePlayer() != null ? renderData.texturePlayer() : renderData.player();
            if (player != null && !OnlineSkinRegistry.isRefreshing() && OnlineSkinRegistry.getIndexedSkinCount() > 0) {
                String queryName = VisualConfigManager.getOnlineQueryName(player);
                if (!queryName.isEmpty()) {
                    try {
                        Identifier onlineGlow = DragonSkins.getPlayerGlow(queryName, handler.stageKey());
                        if (onlineGlow != null && RenderingUtils.hasTexture(onlineGlow)) {
                            cir.setReturnValue(onlineGlow);
                            return;
                        }
                    } catch (Exception ignored) {
                        // Fall through to default glow check
                    }
                }
            }
        }

        Identifier defaultGlow = StageResources.getDefaultSkin(handler.species(), handler.stageKey(), true);
        if (defaultGlow != null
                && Minecraft.getInstance().getResourceManager().getResource(defaultGlow).isPresent()
                && RenderingUtils.hasTexture(defaultGlow)) {
            cir.setReturnValue(defaultGlow);
        } else {
            cir.setReturnValue(null);
        }
    }
}
