package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.common.compat.datamaps.DataMapType;
import by.dragonsurvivalteam.dragonsurvival.registry.DSDataMaps;
import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonFactory;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Serves offline STAGE_RESOURCES and BODY_ICONS data maps discovered from loaded mod jars
 * when connected to vanilla/non-DragonSurvival servers or inside visual render scopes.
 */
@Mixin(value = DataMapType.class, remap = false)
public abstract class MixinDataMapType<R, T> {

    @SuppressWarnings("unchecked")
    @Unique
    private T dsv$lookupFallback(ResourceKey<R> key) {
        if (key == null) {
            return null;
        }
        if ((Object) this == DSDataMaps.STAGE_RESOURCES) {
            return (T) VisualDragonFactory.getStageResourcesMap(key.location());
        }
        if ((Object) this == DSDataMaps.BODY_ICONS) {
            return (T) VisualDragonFactory.getBodyIconsMap(key.location());
        }
        return null;
    }

    @Inject(method = "get(Lnet/minecraft/core/Holder;)Ljava/lang/Object;", at = @At("RETURN"), cancellable = true)
    private void dsv$fallbackGetHolder(Holder<R> holder, CallbackInfoReturnable<T> cir) {
        if (cir.getReturnValue() != null || holder == null) {
            return;
        }
        if (VisualRenderContext.serverSupportsDragonSurvival() && !VisualRenderContext.isInVisualScope()) {
            return;
        }
        holder.unwrapKey().ifPresent(key -> {
            T fallback = dsv$lookupFallback(key);
            if (fallback != null) {
                cir.setReturnValue(fallback);
            }
        });
    }

    @Inject(method = "get(Lnet/minecraft/resources/ResourceKey;)Ljava/lang/Object;", at = @At("RETURN"), cancellable = true)
    private void dsv$fallbackGetKey(ResourceKey<R> key, CallbackInfoReturnable<T> cir) {
        if (cir.getReturnValue() != null || key == null) {
            return;
        }
        if (VisualRenderContext.serverSupportsDragonSurvival() && !VisualRenderContext.isInVisualScope()) {
            return;
        }
        T fallback = dsv$lookupFallback(key);
        if (fallback != null) {
            cir.setReturnValue(fallback);
        }
    }
}
