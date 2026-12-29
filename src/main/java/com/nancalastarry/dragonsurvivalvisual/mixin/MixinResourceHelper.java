package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.registry.dragon.DragonSpecies;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.body.DragonBody;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.stage.DragonStage;
import by.dragonsurvivalteam.dragonsurvival.util.ResourceHelper;
import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonFactory;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Optional;

/**
 * Provides offline Holder.Reference and ResourceKey lookups for DragonSurvival's built-in
 * species, bodies, and stages when connected to vanilla/non-DragonSurvival servers.
 * Real DragonSurvival servers keep using their synced datapack registries untouched.
 */
@Mixin(value = ResourceHelper.class, remap = false)
public abstract class MixinResourceHelper {

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "get", at = @At("HEAD"), cancellable = true, remap = false)
    private static <T> void dsv$fallbackGet(
            HolderLookup.Provider provider,
            ResourceKey<T> key,
            CallbackInfoReturnable<Optional<Holder.Reference<T>>> cir) {
        if (VisualRenderContext.serverSupportsDragonSurvival() || key == null) {
            return;
        }
        ResourceKey<? extends Registry<T>> registryKey = key.registryKey();
        if (DragonSpecies.REGISTRY.equals(registryKey)) {
            Optional opt = VisualDragonFactory.findSpeciesRef(key);
            if (opt.isPresent()) {
                cir.setReturnValue(opt);
            }
        } else if (DragonBody.REGISTRY.equals(registryKey)) {
            Optional opt = VisualDragonFactory.findBodyRef(key);
            if (opt.isPresent()) {
                cir.setReturnValue(opt);
            }
        } else if (DragonStage.REGISTRY.equals(registryKey)) {
            Optional opt = VisualDragonFactory.findStageRef(key);
            if (opt.isPresent()) {
                cir.setReturnValue(opt);
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "all", at = @At("HEAD"), cancellable = true, remap = false)
    private static <T> void dsv$fallbackAll(
            HolderLookup.Provider provider,
            ResourceKey<Registry<T>> registryKey,
            CallbackInfoReturnable<List<Holder.Reference<T>>> cir) {
        if (VisualRenderContext.serverSupportsDragonSurvival() || registryKey == null) {
            return;
        }
        if (DragonSpecies.REGISTRY.equals(registryKey)) {
            cir.setReturnValue((List) VisualDragonFactory.allSpeciesRefs());
        } else if (DragonBody.REGISTRY.equals(registryKey)) {
            cir.setReturnValue((List) VisualDragonFactory.allBodyRefs());
        } else if (DragonStage.REGISTRY.equals(registryKey)) {
            cir.setReturnValue((List) VisualDragonFactory.allStageRefs());
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "keys", at = @At("HEAD"), cancellable = true, remap = false)
    private static <T> void dsv$fallbackKeys(
            HolderLookup.Provider provider,
            ResourceKey<Registry<T>> registryKey,
            CallbackInfoReturnable<List<ResourceKey<T>>> cir) {
        if (VisualRenderContext.serverSupportsDragonSurvival() || registryKey == null) {
            return;
        }
        if (DragonSpecies.REGISTRY.equals(registryKey)) {
            cir.setReturnValue((List) VisualDragonFactory.allSpeciesKeys());
        } else if (DragonBody.REGISTRY.equals(registryKey)) {
            cir.setReturnValue((List) VisualDragonFactory.allBodyKeys());
        } else if (DragonStage.REGISTRY.equals(registryKey)) {
            cir.setReturnValue((List) VisualDragonFactory.allStageKeys());
        }
    }
}
