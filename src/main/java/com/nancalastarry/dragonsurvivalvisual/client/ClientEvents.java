package com.nancalastarry.dragonsurvivalvisual.client;

import by.dragonsurvivalteam.dragonsurvival.input.Keybind;
import com.mojang.blaze3d.platform.InputConstants;
import com.nancalastarry.dragonsurvivalvisual.client.gui.VisualConfigScreen;
import com.nancalastarry.dragonsurvivalvisual.client.gui.VisualDragonEmoteScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;

public final class ClientEvents {
    public static final KeyMapping OPEN_CONFIG_KEY = new KeyMapping(
            "key.dragonsurvivalvisual.open_config",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V,
            "key.categories.dragonsurvivalvisual"
    );

    private ClientEvents() {
    }

    public static void onRegisterKeyMappings(final RegisterKeyMappingsEvent event) {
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
    public static void onRenderTick(final TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            // Safety net: ensure any leaked scope depth from exceptions is cleared every frame
            VisualRenderContext.resetScope();
        }
    }

    @SubscribeEvent
    public static void onClientTick(final TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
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
