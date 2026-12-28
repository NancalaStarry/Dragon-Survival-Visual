package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.common.codecs.MiscCodecs;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.stage.DragonStage;
import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonFactory;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Provides safe fallback growth bounds and default stages on vanilla servers
 * where DragonSurvival's datapack stage registry reload does not run.
 */
@Mixin(value = DragonStage.class, remap = false)
public abstract class MixinDragonStage {

    @Shadow
    private static double minGrowth;

    @Shadow
    private static double maxGrowth;

    @Inject(method = "getBounds", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dsv$fallbackGetBounds(CallbackInfoReturnable<MiscCodecs.Bounds> cir) {
        if (!VisualRenderContext.serverSupportsDragonSurvival() || minGrowth >= maxGrowth) {
            cir.setReturnValue(VisualDragonFactory.getGlobalGrowthBounds());
        }
    }

    @Inject(method = "getDefaultStages", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dsv$fallbackGetDefaultStages(
            HolderLookup.Provider provider,
            CallbackInfoReturnable<HolderSet<DragonStage>> cir) {
        if (!VisualRenderContext.serverSupportsDragonSurvival()) {
            cir.setReturnValue(HolderSet.direct(
                    VisualDragonFactory.getStage("newborn"),
                    VisualDragonFactory.getStage("young"),
                    VisualDragonFactory.getStage("adult")
            ));
        }
    }
}
