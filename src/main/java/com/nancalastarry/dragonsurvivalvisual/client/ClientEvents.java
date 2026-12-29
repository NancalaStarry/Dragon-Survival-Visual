package com.nancalastarry.dragonsurvivalvisual.client;

import by.dragonsurvivalteam.dragonsurvival.input.Keybind;
import com.mojang.blaze3d.platform.InputConstants;
import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.client.gui.VisualConfigScreen;
import com.nancalastarry.dragonsurvivalvisual.client.gui.VisualDragonEmoteScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    private static final KeyMapping.Category KEY_CATEGORY = new KeyMapping.Category(
            Identifier.fromNamespaceAndPath(DragonSurvivalVisual.MODID, "category")
    );

    public static final KeyMapping OPEN_CONFIG_KEY = new KeyMapping(
            "key.dragonsurvivalvisual.open_config",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            KEY_CATEGORY
    );

    private ClientEvents() {
    }

    public static void onRegisterKeyMappings(final RegisterKeyMappingsEvent event) {
        event.registerCategory(KEY_CATEGORY);
        event.register(OPEN_CONFIG_KEY);
    }

    @SubscribeEvent
    public static void onPlayerLogin(final ClientPlayerNetworkEvent.LoggingIn event) {
        VisualRenderContext.onLogin();
    }

    @SubscribeEvent
    public static void onPlayerLogout(final ClientPlayerNetworkEvent.LoggingOut event) {
        VisualRenderContext.onLogout();
    }

    @SubscribeEvent
    public static void onRenderFramePre(final RenderFrameEvent.Pre event) {
        // Safety net: ensure any leaked scope depth from exceptions is cleared every frame
        VisualRenderContext.resetScope();
    }

    @SubscribeEvent
    public static void onClientTickPost(final ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null && OPEN_CONFIG_KEY.consumeClick()) {
            mc.setScreen(new VisualConfigScreen(null));
        } else if (mc.screen == null
                && mc.player != null
                && VisualRenderContext.isVisualModeSupportedOnCurrentServer()
                && VisualRenderContext.shouldRenderAsVisualDragon(mc.player)
                && Keybind.EMOTE_MENU.consumeClick()) {
            VisualDragonEmoteScreen.open(null);
        }
    }
}
