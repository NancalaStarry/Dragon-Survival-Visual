package com.nancalastarry.dragonsurvivalvisual.mixin;

import by.dragonsurvivalteam.dragonsurvival.DragonSurvival;
import by.dragonsurvivalteam.dragonsurvival.common.codecs.StageResources;
import by.dragonsurvivalteam.dragonsurvival.registry.DSDataMaps;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.DragonSpecies;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.stage.DragonStage;
import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonFactory;
import com.nancalastarry.dragonsurvivalvisual.client.VisualHolder;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Provides default dragon skin texture paths and growth icons when StageResources data map
 * is absent (e.g., on vanilla servers) or while inside visual render scope.
 */
@Mixin(value = StageResources.class, remap = false)
public abstract class MixinStageResources {

    @Unique
    private static boolean dsv$isMissingOrVisual(Holder<DragonSpecies> species) {
        if (species instanceof VisualHolder<?>) {
            return true;
        }
        if (VisualRenderContext.serverSupportsDragonSurvival()) {
            return false;
        }
        try {
            return species.getData(DSDataMaps.STAGE_RESOURCES) == null;
        } catch (Exception ignored) {
            return true;
        }
    }

    @Unique
    private static String dsv$shortSpeciesFolder(String speciesPath) {
        return switch (speciesPath) {
            case "forest_dragon" -> "forest";
            case "sea_dragon" -> "sea";
            default -> "cave";
        };
    }

    @Inject(method = "getDefaultSkin", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dsv$fallbackDefaultSkin(
            Holder<DragonSpecies> species,
            ResourceKey<DragonStage> stage,
            boolean glow,
            CallbackInfoReturnable<ResourceLocation> cir) {
        if (species == null || stage == null || !dsv$isMissingOrVisual(species)) {
            return;
        }
        ResourceKey<DragonSpecies> speciesKey = species.getKey();
        if (speciesKey == null) {
            return;
        }
        StageResources.StageResource sr = VisualDragonFactory.getStageResource(speciesKey.location(), stage.location());
        if (sr != null && sr.defaultSkin() != null) {
            ResourceLocation tex = glow ? sr.defaultSkin().glowSkin() : sr.defaultSkin().skin();
            if (tex != null && !DragonSurvival.MISSING_TEXTURE.equals(tex)) {
                cir.setReturnValue(tex);
                return;
            }
        }
        String speciesPath = speciesKey.location().getPath();
        String stagePath = stage.location().getPath();
        String suffix = glow ? "_glow.png" : ".png";
        cir.setReturnValue(DragonSurvival.res("textures/dragon/" + speciesPath + "/" + stagePath + suffix));
    }

    @Inject(method = "getGrowthIcon", at = @At("HEAD"), cancellable = true, remap = false)
    private static void dsv$fallbackGrowthIcon(
            Holder<DragonSpecies> species,
            ResourceKey<DragonStage> stage,
            CallbackInfoReturnable<StageResources.GrowthIcon> cir) {
        if (species == null || stage == null || !dsv$isMissingOrVisual(species)) {
            return;
        }
        ResourceKey<DragonSpecies> speciesKey = species.getKey();
        if (speciesKey == null) {
            return;
        }
        StageResources.StageResource sr = VisualDragonFactory.getStageResource(speciesKey.location(), stage.location());
        if (sr != null && sr.growthIcon() != null) {
            cir.setReturnValue(sr.growthIcon());
            return;
        }
        String folder = dsv$shortSpeciesFolder(speciesKey.location().getPath());
        String stagePath = stage.location().getPath();
        ResourceLocation hover = DragonSurvival.res("textures/gui/custom/stage/" + folder + "/" + stagePath + "_stage_hover.png");
        ResourceLocation main = DragonSurvival.res("textures/gui/custom/stage/" + folder + "/" + stagePath + "_stage_main.png");
        cir.setReturnValue(new StageResources.GrowthIcon(hover, main));
    }
}
