package com.nancalastarry.dragonsurvivalvisual.client.gui;

import by.dragonsurvivalteam.dragonsurvival.client.gui.screens.DragonEmoteScreen;
import by.dragonsurvivalteam.dragonsurvival.client.gui.widgets.buttons.TabButton;
import by.dragonsurvivalteam.dragonsurvival.client.render.ClientDragonRenderer;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.List;

/**
 * Pure-visual wrapper around DragonSurvival's native DragonEmoteScreen.
 * Strips DragonSurvival's server-dependent inventory/ability tab buttons and
 * wraps all rendering/input in VisualRenderContext scope.
 */
public class VisualDragonEmoteScreen extends DragonEmoteScreen {
    private final Screen returnScreen;

    private VisualDragonEmoteScreen(Screen returnScreen) {
        super();
        this.returnScreen = returnScreen;
    }

    public static void open(Screen returnScreen) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.level == null) {
            return;
        }
        VisualRenderContext.pushScope();
        try {
            ClientDragonRenderer.getOrCreateDragon(mc.player);
            mc.setScreen(new VisualDragonEmoteScreen(returnScreen));
        } finally {
            VisualRenderContext.popScope();
        }
    }

    @Override
    public void init() {
        VisualRenderContext.pushScope();
        try {
            super.init();
            for (GuiEventListener child : List.copyOf(this.children())) {
                if (child instanceof TabButton tab) {
                    this.removeWidget(tab);
                }
            }
        } finally {
            VisualRenderContext.popScope();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        VisualRenderContext.pushScope();
        try {
            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        } finally {
            VisualRenderContext.popScope();
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        VisualRenderContext.pushScope();
        try {
            return super.mouseClicked(event, isDoubleClick);
        } finally {
            VisualRenderContext.popScope();
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        VisualRenderContext.pushScope();
        try {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        } finally {
            VisualRenderContext.popScope();
        }
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(returnScreen);
        }
    }
}
