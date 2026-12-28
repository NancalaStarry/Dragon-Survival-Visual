package com.nancalastarry.dragonsurvivalvisual.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Consumer;

/**
 * Confirmation screen shown when importing a player override list JSON that contains
 * player names already present in the current list.
 */
public class OverrideImportConflictScreen extends Screen {
    private static final int MAX_SHOWN_NAMES = 8;

    public enum Resolution {
        OVERWRITE,
        SKIP,
        CANCEL
    }

    private final Screen parent;
    private final String fileName;
    private final List<String> conflictNames;
    private final int newCount;
    private final Consumer<Resolution> callback;

    public OverrideImportConflictScreen(
            Screen parent,
            String fileName,
            List<String> conflictNames,
            int newCount,
            Consumer<Resolution> callback) {
        super(Component.translatable("gui.dragonsurvivalvisual.conflict.title"));
        this.parent = parent;
        this.fileName = fileName;
        this.conflictNames = List.copyOf(conflictNames);
        this.newCount = newCount;
        this.callback = callback;
    }

    @Override
    protected void init() {
        int btnW = 104;
        int gap = 6;
        int totalW = btnW * 3 + gap * 2;
        int startX = this.width / 2 - totalW / 2;
        int y = this.height - 40;

        addRenderableWidget(Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.conflict.overwrite"),
                btn -> finish(Resolution.OVERWRITE)
        ).bounds(startX, y, btnW, 20).build());

        addRenderableWidget(Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.conflict.skip"),
                btn -> finish(Resolution.SKIP)
        ).bounds(startX + btnW + gap, y, btnW, 20).build());

        addRenderableWidget(Button.builder(
                CommonComponents.GUI_CANCEL,
                btn -> finish(Resolution.CANCEL)
        ).bounds(startX + (btnW + gap) * 2, y, btnW, 20).build());
    }

    private void finish(Resolution resolution) {
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
        if (this.callback != null) {
            this.callback.accept(resolution);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        int centerX = this.width / 2;
        int y = Math.max(32, this.height / 2 - 70);

        graphics.drawCenteredString(this.font, this.title, centerX, y, 0xFFFFFF);
        y += 18;

        graphics.drawCenteredString(
                this.font,
                Component.translatable("gui.dragonsurvivalvisual.conflict.summary",
                        fileName, conflictNames.size(), newCount),
                centerX, y, 0xDDDDDD
        );
        y += 16;

        int shown = Math.min(MAX_SHOWN_NAMES, conflictNames.size());
        for (int i = 0; i < shown; i++) {
            graphics.drawCenteredString(this.font, conflictNames.get(i), centerX, y, 0xFFAA00);
            y += 12;
        }
        if (conflictNames.size() > MAX_SHOWN_NAMES) {
            graphics.drawCenteredString(
                    this.font,
                    Component.translatable("gui.dragonsurvivalvisual.conflict.more", conflictNames.size()),
                    centerX, y, 0xAAAAAA
            );
        }
    }

    @Override
    public void onClose() {
        finish(Resolution.CANCEL);
    }
}
