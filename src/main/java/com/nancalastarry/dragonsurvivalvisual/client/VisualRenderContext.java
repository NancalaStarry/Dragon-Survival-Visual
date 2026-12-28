package com.nancalastarry.dragonsurvivalvisual.client;

import by.dragonsurvivalteam.dragonsurvival.common.capability.DragonStateProvider;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import com.nancalastarry.dragonsurvivalvisual.config.VisualProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.ConnectionData;
import net.minecraftforge.network.NetworkHooks;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages server capability detection and the ThreadLocal visual render scope.
 * Never sleeps on the main thread and never modifies the player's real DragonStateHandler.
 */
public final class VisualRenderContext {
    private static final ResourceLocation DS_CHANNEL_ID = new ResourceLocation("dragonsurvival", "main");

    private static final ThreadLocal<Integer> VISUAL_SCOPE_DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<Boolean> CHECKING_REAL_STATE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private static final Map<UUID, VisualDragonStateHandler> HANDLER_CACHE = new ConcurrentHashMap<>();

    private static volatile Boolean cachedServerHasDs = null;

    private VisualRenderContext() {
    }

    public static void onLogin() {
        invalidateHandlers();
        cachedServerHasDs = detectServerHasDragonSurvival();
        if (isVisualModeSupportedOnCurrentServer()) {
            OnlineSkinRegistry.ensureInitializedAsync();
        }
    }

    public static void onLogout() {
        invalidateHandlers();
        cachedServerHasDs = null;
        resetScope();
    }

    public static void invalidateHandlers() {
        HANDLER_CACHE.clear();
    }

    public static boolean serverSupportsDragonSurvival() {
        Boolean cached = cachedServerHasDs;
        if (cached != null) {
            return cached;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getConnection() == null) {
            return false;
        }
        boolean has = detectServerHasDragonSurvival();
        cachedServerHasDs = has;
        return has;
    }

    public static boolean isConnectedToNonDsServer() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.getConnection() == null) {
                return false;
            }
            return !serverSupportsDragonSurvival();
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean detectServerHasDragonSurvival() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.getConnection() == null) {
                return false;
            }
            Connection connection = mc.getConnection().getConnection();
            if (connection == null || NetworkHooks.isVanillaConnection(connection)) {
                return false;
            }
            ConnectionData data = NetworkHooks.getConnectionData(connection);
            return data != null && data.getChannels().containsKey(DS_CHANNEL_ID);
        } catch (Exception ignored) {
            return false;
        }
    }

    public static void pushScope() {
        VISUAL_SCOPE_DEPTH.set(VISUAL_SCOPE_DEPTH.get() + 1);
    }

    public static void popScope() {
        int next = VISUAL_SCOPE_DEPTH.get() - 1;
        VISUAL_SCOPE_DEPTH.set(Math.max(0, next));
    }

    public static void resetScope() {
        VISUAL_SCOPE_DEPTH.set(0);
        CHECKING_REAL_STATE.set(Boolean.FALSE);
    }

    public static boolean isInVisualScope() {
        return VISUAL_SCOPE_DEPTH.get() > 0;
    }

    public static boolean isCheckingRealState() {
        return Boolean.TRUE.equals(CHECKING_REAL_STATE.get());
    }

    public static boolean isRealDragon(Player player) {
        if (player == null) return false;
        boolean prev = Boolean.TRUE.equals(CHECKING_REAL_STATE.get());
        CHECKING_REAL_STATE.set(Boolean.TRUE);
        try {
            return DragonStateProvider.getData(player).isDragon();
        } catch (Exception e) {
            return false;
        } finally {
            CHECKING_REAL_STATE.set(prev);
        }
    }

    public static boolean isSingleplayerOrLan() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null) {
                return false;
            }
            if (mc.hasSingleplayerServer()) {
                return true;
            }
            return mc.getCurrentServer() != null && mc.getCurrentServer().isLan();
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isVisualModeSupportedOnCurrentServer() {
        return !serverSupportsDragonSurvival() || isSingleplayerOrLan();
    }

    public static boolean shouldRenderAsVisualDragon(Player player) {
        if (player == null) return false;
        VisualProfile cfg = VisualConfigManager.get();
        if (!cfg.enabled) {
            return false;
        }
        if (serverSupportsDragonSurvival()) {
            if (!isSingleplayerOrLan()) {
                return false;
            }
            if (isRealDragon(player)) {
                return false;
            }
        }
        return VisualConfigManager.resolveProfileFor(player).isPresent();
    }

    public static Optional<VisualProfile.PlayerVisualProfile> getActiveProfile(Player player) {
        if (!shouldRenderAsVisualDragon(player)) {
            return Optional.empty();
        }
        return VisualConfigManager.resolveProfileFor(player);
    }

    public static VisualDragonStateHandler getVisualHandler(Player player) {
        return HANDLER_CACHE.computeIfAbsent(player.getUUID(), uuid -> {
            VisualProfile.PlayerVisualProfile profile = VisualConfigManager.resolveProfileFor(player)
                    .orElseGet(VisualProfile.PlayerVisualProfile::new);
            return new VisualDragonStateHandler(profile);
        });
    }
}
