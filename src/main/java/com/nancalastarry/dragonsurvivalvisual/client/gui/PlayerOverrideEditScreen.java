package com.nancalastarry.dragonsurvivalvisual.client.gui;

import by.dragonsurvivalteam.dragonsurvival.client.skin_editor_system.CustomizationFileHandler;
import com.nancalastarry.dragonsurvivalvisual.client.LocalSkinManager;
import com.nancalastarry.dragonsurvivalvisual.client.OnlineSkinRegistry;
import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonFactory;
import com.nancalastarry.dragonsurvivalvisual.config.VisualProfile;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Reusable sub-screen for editing a specific player's visual dragon override.
 */
public class PlayerOverrideEditScreen extends Screen {
    private final Screen parent;
    private final VisualProfile.NamedPlayerProfile target;
    private final VisualProfile.PlayerVisualProfile draft;
    private final Runnable onSaved;

    public PlayerOverrideEditScreen(
            Screen parent,
            VisualProfile.NamedPlayerProfile target,
            Runnable onSaved) {
        super(Component.translatable("gui.dragonsurvivalvisual.override.title", target.playerName));
        this.parent = parent;
        this.target = target;
        this.draft = target.profile.copy();
        this.onSaved = onSaved;
    }

    @Override
    protected void init() {
        this.clearWidgets();
        int centerX = this.width / 2;
        int colW = 152;
        int gap = 8;
        int leftX = centerX - colW - gap / 2;
        int rightX = centerX + gap / 2;
        int y = 40;
        int rowH = 24;

        // Row 1: Species & Body
        addRenderableWidget(Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.species", labelSpecies(draft.species)),
                btn -> {
                    draft.species = VisualProfile.nextOption(VisualDragonFactory.getSpeciesOptions(), draft.species);
                    draft.sanitize();
                    rebuildWidgets();
                }
        ).bounds(leftX, y, colW, 20).build());

        addRenderableWidget(Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.body", labelBody(draft.body)),
                btn -> {
                    draft.body = VisualProfile.nextOption(VisualDragonFactory.getBodyOptionsForSpecies(draft.species), draft.body);
                    if (draft.skinSource == VisualProfile.SkinSource.EDITOR_SLOT) {
                        rebuildWidgets();
                    } else {
                        btn.setMessage(Component.translatable("gui.dragonsurvivalvisual.body", labelBody(draft.body)));
                    }
                }
        ).bounds(rightX, y, colW, 20).build());
        y += rowH;

        // Row 2: Stage & Scale slider
        addRenderableWidget(Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.stage", labelStage(draft.stage)),
                btn -> {
                    draft.stage = VisualProfile.nextOption(VisualDragonFactory.getStageOptionsForSpecies(draft.species), draft.stage);
                    btn.setMessage(Component.translatable("gui.dragonsurvivalvisual.stage", labelStage(draft.stage)));
                }
        ).bounds(leftX, y, colW, 20).build());

        addRenderableWidget(new ScaleSlider(rightX, y, colW, 20, draft.scale, val -> draft.scale = val));
        y += rowH;

        // Row 3: Wings & Glow
        addRenderableWidget(Button.builder(
                boolLabel("gui.dragonsurvivalvisual.wings", draft.showWings),
                btn -> {
                    draft.showWings = !draft.showWings;
                    btn.setMessage(boolLabel("gui.dragonsurvivalvisual.wings", draft.showWings));
                }
        ).bounds(leftX, y, colW, 20).build());

        addRenderableWidget(Button.builder(
                boolLabel("gui.dragonsurvivalvisual.glow", draft.enableGlow),
                btn -> {
                    draft.enableGlow = !draft.enableGlow;
                    btn.setMessage(boolLabel("gui.dragonsurvivalvisual.glow", draft.enableGlow));
                }
        ).bounds(rightX, y, colW, 20).build());
        y += rowH + 4;

        // Row 4: Skin source cycle (full width)
        int fullW = colW * 2 + gap;
        addRenderableWidget(Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.skin_source", labelSkinSource(draft.skinSource)),
                btn -> {
                    draft.skinSource = draft.skinSource.next();
                    rebuildWidgets();
                }
        ).bounds(leftX, y, fullW, 20).build());
        y += rowH;

        // Conditional skin source controls
        if (draft.skinSource == VisualProfile.SkinSource.EDITOR_SLOT) {
            addRenderableWidget(Button.builder(
                    labelEditorSlot(draft.editorSlot, draft),
                    btn -> {
                        draft.editorSlot = (draft.editorSlot % CustomizationFileHandler.MAX_SAVE_SLOTS) + 1;
                        btn.setMessage(labelEditorSlot(draft.editorSlot, draft));
                    }
            ).bounds(leftX, y, fullW, 20).build());
        } else if (draft.skinSource == VisualProfile.SkinSource.ONLINE) {
            addRenderableWidget(Button.builder(
                    Component.translatable("gui.dragonsurvivalvisual.refresh_online"),
                    btn -> OnlineSkinRegistry.triggerAsyncRefresh(true)
            ).bounds(leftX, y, fullW, 20).build());
        } else if (draft.skinSource == VisualProfile.SkinSource.LOCAL_PNG) {
            String currentLabel = (draft.localSkinFile == null || draft.localSkinFile.isBlank())
                    ? Component.translatable("gui.dragonsurvivalvisual.local_skin_none").getString()
                    : draft.localSkinFile;

            addRenderableWidget(Button.builder(
                    Component.translatable("gui.dragonsurvivalvisual.local_skin_file", currentLabel),
                    btn -> {
                        List<String> avail = LocalSkinManager.getAvailableSkins();
                        if (avail.isEmpty()) {
                            draft.localSkinFile = "";
                        } else {
                            int idx = avail.indexOf(draft.localSkinFile);
                            draft.localSkinFile = avail.get((idx + 1) % avail.size());
                        }
                        String next = draft.localSkinFile.isBlank()
                                ? Component.translatable("gui.dragonsurvivalvisual.local_skin_none").getString()
                                : draft.localSkinFile;
                        btn.setMessage(Component.translatable("gui.dragonsurvivalvisual.local_skin_file", next));
                    }
            ).bounds(leftX, y, fullW, 20).build());
            y += rowH;

            addRenderableWidget(Button.builder(
                    Component.translatable("gui.dragonsurvivalvisual.rescan_skins"),
                    btn -> {
                        LocalSkinManager.clearCache();
                        rebuildWidgets();
                    }
            ).bounds(leftX, y, colW, 20).build());

            addRenderableWidget(Button.builder(
                    Component.translatable("gui.dragonsurvivalvisual.open_skins_folder"),
                    btn -> Util.getPlatform().openFile(LocalSkinManager.getSkinsDir().toFile())
            ).bounds(rightX, y, colW, 20).build());
        }

        // Bottom buttons
        int bottomY = this.height - 30;
        addRenderableWidget(Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.save"),
                btn -> {
                    draft.sanitize();
                    target.profile = draft;
                    if (onSaved != null) {
                        onSaved.run();
                    }
                    this.minecraft.setScreen(parent);
                }
        ).bounds(leftX, bottomY, colW, 20).build());

        addRenderableWidget(Button.builder(
                CommonComponents.GUI_CANCEL,
                btn -> this.minecraft.setScreen(parent)
        ).bounds(rightX, bottomY, colW, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);
        if (draft.skinSource == VisualProfile.SkinSource.LOCAL_PNG && LocalSkinManager.getAvailableSkins().isEmpty()) {
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("gui.dragonsurvivalvisual.local_skin_empty_hint"),
                    this.width / 2,
                    198,
                    0xAAAAAA
            );
        }
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    static Component labelEditorSlot(int slot, VisualProfile.PlayerVisualProfile profile) {
        Component status = Component.translatable("gui.dragonsurvivalvisual.editor_slot_empty");
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.level != null) {
                CustomizationFileHandler.SavedCustomization saved =
                        CustomizationFileHandler.load(slot, mc.level.registryAccess());
                if (saved != null && saved.getCustomization() != null) {
                    status = Component.translatable("gui.dragonsurvivalvisual.editor_slot_filled");
                    if (profile != null) {
                        ResourceLocation expectedSpecies = VisualDragonFactory.normalizeId(profile.species, "cave_dragon");
                        ResourceLocation savedSpecies = saved.getDragonSpecies() != null
                                ? saved.getDragonSpecies().location()
                                : null;
                        if (savedSpecies == null || !savedSpecies.equals(expectedSpecies)) {
                            Component speciesLabel = savedSpecies != null
                                    ? labelSpecies(savedSpecies.toString())
                                    : Component.literal("?");
                            status = Component.translatable(
                                    "gui.dragonsurvivalvisual.editor_slot_mismatch_species",
                                    speciesLabel
                            );
                        } else {
                            ResourceLocation expectedModel = VisualDragonFactory.getBody(profile.body).value().model();
                            ResourceLocation savedModel = saved.getDragonModel();
                            if (savedModel == null || !savedModel.equals(expectedModel)) {
                                status = Component.translatable("gui.dragonsurvivalvisual.editor_slot_mismatch_model");
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return Component.translatable("gui.dragonsurvivalvisual.editor_slot", slot, status);
    }

    static Component boolLabel(String key, boolean value) {
        return Component.translatable(key,
                Component.translatable(value ? "gui.dragonsurvivalvisual.on" : "gui.dragonsurvivalvisual.off"));
    }

    static Component labelSpecies(String species) {
        ResourceLocation id = VisualDragonFactory.normalizeId(species, "cave_dragon");
        return resolveTranslated("dragon_species", id);
    }

    static Component labelBody(String body) {
        ResourceLocation id = VisualDragonFactory.normalizeId(body, "center");
        return resolveTranslated("dragon_body", id);
    }

    static Component labelStage(String stage) {
        ResourceLocation id = VisualDragonFactory.normalizeId(stage, "adult");
        return resolveTranslated("dragon_stage", id);
    }

    private static Component resolveTranslated(String prefix, ResourceLocation id) {
        String key = prefix + "." + id.getNamespace() + "." + id.getPath();
        if (I18n.exists(key)) {
            return Component.translatable(key);
        }
        String fallbackKey = prefix + ".dragonsurvival." + id.getPath();
        if (I18n.exists(fallbackKey)) {
            return Component.translatable(fallbackKey);
        }
        return Component.literal(id.getPath());
    }

    static Component labelSkinSource(VisualProfile.SkinSource source) {
        return Component.translatable("gui.dragonsurvivalvisual.skin_source." + source.name().toLowerCase());
    }

    static class ScaleSlider extends AbstractSliderButton {
        private static final float MIN = 0.50f;
        private static final float MAX = 1.50f;
        private final java.util.function.Consumer<Float> onChange;

        ScaleSlider(int x, int y, int width, int height, float currentScale, java.util.function.Consumer<Float> onChange) {
            super(x, y, width, height, Component.empty(), (currentScale - MIN) / (MAX - MIN));
            this.onChange = onChange;
            updateMessage();
        }

        private float scaleValue() {
            float raw = (float) (MIN + this.value * (MAX - MIN));
            return Math.round(raw * 20.0f) / 20.0f; // 0.05 steps
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.translatable("gui.dragonsurvivalvisual.scale",
                    String.format("%.2fx", scaleValue())));
        }

        @Override
        protected void applyValue() {
            onChange.accept(scaleValue());
        }
    }
}
