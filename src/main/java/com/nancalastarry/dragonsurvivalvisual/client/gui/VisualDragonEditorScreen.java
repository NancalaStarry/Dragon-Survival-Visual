package com.nancalastarry.dragonsurvivalvisual.client.gui;

import by.dragonsurvivalteam.dragonsurvival.client.gui.screens.dragon_editor.DragonEditorScreen;
import by.dragonsurvivalteam.dragonsurvival.client.skin_editor_system.CustomizationFileHandler;
import by.dragonsurvivalteam.dragonsurvival.client.skin_editor_system.objects.DragonStageCustomization;
import by.dragonsurvivalteam.dragonsurvival.client.skin_editor_system.objects.SkinPreset;
import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateHandler;
import by.dragonsurvivalteam.dragonsurvival.common.codecs.UnlockableBehavior;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.DragonSpecies;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.body.DragonBody;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.stage.DragonStage;
import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonFactory;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import com.nancalastarry.dragonsurvivalvisual.config.VisualProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Pure-visual wrapper around DragonSurvival's native "妆饰龙形" (DragonEditorScreen).
 * Saves edits ONLY to DragonSurvival's local customization slot file and our visual config,
 * never mutating the player's real DragonStateHandler and never sending server packets.
 */
public class VisualDragonEditorScreen extends DragonEditorScreen {
    private final Screen returnScreen;
    private final VisualProfile draft;

    private VisualDragonEditorScreen(
            Screen returnScreen,
            VisualProfile draft,
            Holder<DragonSpecies> species,
            List<UnlockableBehavior.BodyEntry> bodies) {
        super(species, bodies, true);
        this.returnScreen = returnScreen;
        this.draft = draft;
        this.selectedSaveSlot = Math.max(
                CustomizationFileHandler.STARTING_SLOT,
                Math.min(CustomizationFileHandler.MAX_SAVE_SLOTS, draft.selfProfile.editorSlot)
        );
    }

    public static void open(Screen returnScreen, VisualProfile draft) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null) {
            return;
        }
        VisualRenderContext.pushScope();
        try {
            Holder<DragonSpecies> species = VisualDragonFactory.getSpecies(draft.selfProfile.species);
            Holder<DragonBody> body = VisualDragonFactory.getBody(draft.selfProfile.body);
            Holder<DragonStage> stage = VisualDragonFactory.getStage(draft.selfProfile.stage);

            HashMap<ResourceKey<DragonSpecies>, SkinPreset> presets = HANDLER.getSkinData().skinPresets.get();
            for (Holder.Reference<DragonSpecies> s : VisualDragonFactory.allSpeciesRefs()) {
                ResourceKey<DragonSpecies> sKey = s.key();
                SkinPreset preset = presets.get(sKey);
                if (preset == null || preset.isEmpty()) {
                    preset = new SkinPreset();
                    preset.initDefaults(s, body.value().model());
                    presets.put(sKey, preset);
                }
            }

            HANDLER.setBody(null, body);
            HANDLER.setSpecies(null, species);
            HANDLER.setDesiredGrowth(null, stage.value().growthRange().min());

            List<UnlockableBehavior.BodyEntry> bodies = new ArrayList<>();
            for (Holder<DragonBody> bh : species.value().bodies()) {
                bodies.add(new UnlockableBehavior.BodyEntry(bh, true));
            }
            if (bodies.isEmpty()) {
                for (Holder.Reference<DragonBody> bh : VisualDragonFactory.allBodyRefs()) {
                    bodies.add(new UnlockableBehavior.BodyEntry(bh, true));
                }
            }
            VisualDragonEditorScreen editor = new VisualDragonEditorScreen(returnScreen, draft, species, bodies);
            editor.body = body;
            editor.stage = stage;
            mc.setScreen(editor);
        } catch (Exception e) {
            DragonSurvivalVisual.LOGGER.error("Failed to open VisualDragonEditorScreen", e);
            mc.setScreen(returnScreen);
        } finally {
            VisualRenderContext.popScope();
        }
    }

    @Override
    public void init() {
        VisualRenderContext.pushScope();
        try {
            super.init();
        } catch (Exception e) {
            DragonSurvivalVisual.LOGGER.error("Failed to initialize VisualDragonEditorScreen", e);
            if (this.minecraft != null) {
                this.minecraft.setScreen(returnScreen);
            }
        } finally {
            VisualRenderContext.popScope();
        }
    }

    @Override
    public boolean dragonWouldChange(DragonStateHandler handler) {
        // Pure-visual editor never mutates real player dragon state or progress.
        return false;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        VisualRenderContext.pushScope();
        try {
            super.render(guiGraphics, mouseX, mouseY, partialTick);
        } finally {
            VisualRenderContext.popScope();
        }
    }

    @Override
    public void confirm() {
        Minecraft mc = this.minecraft;
        if (mc != null && mc.player != null && mc.level != null) {
            try {
                RegistryAccess registryAccess = mc.level.registryAccess();
                // Sync editor species/body/stage into the static preview HANDLER before saving slot
                if (this.species != null) {
                    HANDLER.setSpecies(null, this.species);
                    draft.selfProfile.species = extractId(this.species.unwrapKey().orElse(null), draft.selfProfile.species);
                }
                if (this.body != null) {
                    HANDLER.setBody(null, this.body);
                    draft.selfProfile.body = extractId(this.body.unwrapKey().orElse(null), draft.selfProfile.body);
                }
                if (this.stage != null) {
                    draft.selfProfile.stage = extractId(this.stage.unwrapKey().orElse(null), draft.selfProfile.stage);
                }

                DragonStageCustomization currentCust = HANDLER.getCurrentStageCustomization();
                if (currentCust != null) {
                    draft.selfProfile.showWings = currentCust.wings;
                }

                CustomizationFileHandler.save(HANDLER, this.selectedSaveSlot, registryAccess);

                draft.selfProfile.skinSource = VisualProfile.SkinSource.EDITOR_SLOT;
                draft.selfProfile.editorSlot = this.selectedSaveSlot;
                VisualConfigManager.applyAndSave(draft);

                mc.level.playSound(mc.player, mc.player.blockPosition(),
                        SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1.0f, 0.9f);
            } catch (Exception e) {
                DragonSurvivalVisual.LOGGER.error("Failed to save visual dragon editor customization", e);
            }
        }
        if (mc != null) {
            mc.setScreen(returnScreen);
        }
    }

    @Override
    public void onClose() {
        VisualRenderContext.invalidateHandlers();
        if (this.minecraft != null) {
            this.minecraft.setScreen(returnScreen);
        }
    }

    private static String extractId(ResourceKey<?> key, String fallback) {
        return key != null ? key.location().toString() : fallback;
    }
}
