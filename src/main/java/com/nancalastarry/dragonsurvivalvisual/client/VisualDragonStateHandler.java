package com.nancalastarry.dragonsurvivalvisual.client;

import by.dragonsurvivalteam.dragonsurvival.client.skin_editor_system.CustomizationFileHandler;
import by.dragonsurvivalteam.dragonsurvival.client.skin_editor_system.objects.DragonStageCustomization;
import by.dragonsurvivalteam.dragonsurvival.client.skin_editor_system.objects.SkinPreset;
import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateHandler;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.DragonSpecies;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.body.DragonBody;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.stage.DragonStage;
import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.config.VisualProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.Lazy;

import java.util.HashMap;

/**
 * Pure-visual DragonStateHandler returned only during VisualRenderContext scopes.
 * Never attached to the player entity and never alters hitboxes or attributes.
 */
public class VisualDragonStateHandler extends DragonStateHandler {
    private final VisualProfile.PlayerVisualProfile profile;
    private final Holder<DragonSpecies> speciesHolder;
    private final Holder<DragonBody> bodyHolder;
    private final Holder<DragonStage> stageHolder;
    private DragonStageCustomization customization;
    private boolean hasEditorSlot = false;

    public VisualDragonStateHandler(VisualProfile.PlayerVisualProfile profile) {
        super();
        this.profile = profile.copy();
        this.profile.sanitize();
        this.speciesHolder = VisualDragonFactory.getSpecies(this.profile.species);
        this.bodyHolder = VisualDragonFactory.getBody(this.profile.body);
        this.stageHolder = VisualDragonFactory.getStage(this.profile.stage);

        this.customization = new DragonStageCustomization();
        this.customization.wings = this.profile.showWings;
        this.customization.defaultSkin = true;

        if (this.profile.skinSource == VisualProfile.SkinSource.EDITOR_SLOT) {
            loadEditorSlotCustomization();
        }

        this.getSkinData().renderCustomSkin = (this.profile.skinSource == VisualProfile.SkinSource.ONLINE);
    }

    private void loadEditorSlotCustomization() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.level == null) {
                return;
            }
            HolderLookup.Provider provider = mc.level.registryAccess();
            CustomizationFileHandler.SavedCustomization saved =
                    CustomizationFileHandler.load(this.profile.editorSlot, provider);
            if (saved != null && saved.getCustomization() != null) {
                boolean speciesMatch = saved.getDragonSpecies() != null
                        && saved.getDragonSpecies().equals(speciesKey());
                boolean modelMatch = saved.getDragonModel() != null
                        && saved.getDragonModel().equals(this.bodyHolder.value().model());
                if (!speciesMatch || !modelMatch) {
                    this.hasEditorSlot = false;
                    return;
                }
                this.customization = saved.getCustomization().copy(provider);
                this.customization.defaultSkin = false;
                this.customization.wings = this.profile.showWings;
                this.hasEditorSlot = true;
                this.getSkinData().recompileSkin.put(stageKey(), Boolean.TRUE);
                this.getSkinData().isCompiled.put(stageKey(), Boolean.FALSE);
            }
        } catch (Exception e) {
            DragonSurvivalVisual.LOGGER.warn("Failed to load editor slot {} for visual dragon",
                    this.profile.editorSlot, e);
            this.hasEditorSlot = false;
        }
    }

    public VisualProfile.PlayerVisualProfile getProfile() {
        return profile;
    }

    public boolean hasEditorSlotCustomization() {
        return hasEditorSlot;
    }

    @Override
    public boolean isDragon() {
        return true;
    }

    @Override
    public Holder<DragonSpecies> species() {
        return speciesHolder;
    }

    @Override
    public ResourceKey<DragonSpecies> speciesKey() {
        return speciesHolder.unwrapKey().orElseThrow();
    }

    @Override
    public ResourceLocation speciesId() {
        return speciesHolder.unwrapKey().orElseThrow().location();
    }

    @Override
    public Holder<DragonBody> body() {
        return bodyHolder;
    }

    @Override
    public ResourceKey<DragonBody> bodyKey() {
        return bodyHolder.unwrapKey().orElseThrow();
    }

    @Override
    public ResourceLocation bodyId() {
        return bodyHolder.unwrapKey().orElseThrow().location();
    }

    @Override
    public Holder<DragonStage> stage() {
        return stageHolder;
    }

    @Override
    public ResourceKey<DragonStage> stageKey() {
        return stageHolder.unwrapKey().orElseThrow();
    }

    @Override
    public ResourceLocation stageId() {
        return stageHolder.unwrapKey().orElseThrow().location();
    }

    @Override
    public ResourceLocation getModel() {
        return bodyHolder.value().model();
    }

    @Override
    public double getVisualScale(Player player, float partialTick) {
        return profile.scale;
    }

    @Override
    public DragonStageCustomization getCurrentStageCustomization() {
        return customization;
    }

    @Override
    public SkinPreset getSkinPresetForSpecies(Holder<DragonSpecies> species, Holder<DragonBody> body) {
        Holder<DragonSpecies> targetSpecies = species != null ? species : this.speciesHolder;
        Holder<DragonBody> targetBody = body != null ? body : this.bodyHolder;
        HashMap<ResourceKey<DragonSpecies>, SkinPreset> presets = this.getSkinData().skinPresets.get();
        ResourceKey<DragonSpecies> key = targetSpecies.unwrapKey().orElseThrow();
        SkinPreset preset = presets.get(key);
        if (preset == null || preset.isEmpty()) {
            preset = new SkinPreset();
            preset.initDefaults(targetSpecies, targetBody.value().model());
            if (hasEditorSlot && this.customization != null && key.equals(this.speciesHolder.unwrapKey().orElseThrow())) {
                DragonStageCustomization custom = this.customization;
                preset.put(stageKey(), Lazy.of(() -> custom));
            }
            presets.put(key, preset);
        }
        return preset;
    }

    @Override
    public boolean needsSkinRecompilation() {
        if (!hasEditorSlot) {
            return false;
        }
        ResourceKey<DragonStage> key = stageKey();
        return !Boolean.TRUE.equals(getSkinData().isCompiled.get(key))
                || Boolean.TRUE.equals(getSkinData().recompileSkin.get(key));
    }

    @Override
    public double getGrowth() {
        var bounds = stageHolder.value().growthRange();
        return (bounds.min() + bounds.max()) * 0.5;
    }

    @Override
    public double getDesiredGrowth() {
        return getGrowth();
    }
}
