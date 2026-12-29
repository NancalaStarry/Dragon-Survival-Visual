package com.nancalastarry.dragonsurvivalvisual.client;

import by.dragonsurvivalteam.dragonsurvival.client.skins.DragonSkins;
import by.dragonsurvivalteam.dragonsurvival.client.skins.GiteeSkinLoader;
import by.dragonsurvivalteam.dragonsurvival.client.skins.SkinObject;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.stage.DragonStage;
import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import net.minecraft.resources.ResourceKey;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Asynchronously indexes DragonSurvival's online skin database (GitHub + Gitee mirror)
 * and tracks live connectivity without blocking the Minecraft render thread.
 */
public final class OnlineSkinRegistry {
    private static final List<String> STAGE_PRIORITY = List.of("adult", "young", "newborn");

    public enum Status {
        UNKNOWN,
        CHECKING,
        CONNECTED_GITHUB,
        CONNECTED_GITEE,
        UNREACHABLE
    }

    private static volatile Status status = Status.UNKNOWN;
    private static volatile int indexedSkinCount = 0;
    private static volatile Map<String, Set<String>> playerStages = Map.of();
    private static final AtomicBoolean REFRESHING = new AtomicBoolean(false);

    private OnlineSkinRegistry() {
    }

    public static Status getStatus() {
        return status;
    }

    public static int getIndexedSkinCount() {
        return indexedSkinCount;
    }

    public static boolean isRefreshing() {
        return REFRESHING.get();
    }

    /**
     * Reads a defensive immutable snapshot from DragonSkins.USER_SKINS without network I/O.
     */
    public static void syncSnapshotFromDragonSkins() {
        try {
            Map<String, Set<String>> index = new HashMap<>();
            int count = 0;

            List<Map.Entry<ResourceKey<DragonStage>, HashMap<String, SkinObject>>> stageEntries =
                    List.copyOf(DragonSkins.USER_SKINS.entrySet());
            for (Map.Entry<ResourceKey<DragonStage>, HashMap<String, SkinObject>> stageEntry : stageEntries) {
                ResourceKey<DragonStage> stageKey = stageEntry.getKey();
                HashMap<String, SkinObject> users = stageEntry.getValue();
                if (stageKey == null || users == null) {
                    continue;
                }
                String stagePath = stageKey.identifier().getPath();
                List<Map.Entry<String, SkinObject>> userEntries = List.copyOf(users.entrySet());
                for (Map.Entry<String, SkinObject> userEntry : userEntries) {
                    String username = userEntry.getKey();
                    SkinObject obj = userEntry.getValue();
                    if (username == null || username.isBlank() || obj == null || obj.glow) {
                        continue;
                    }
                    index.computeIfAbsent(username, k -> new HashSet<>()).add(stagePath);
                    count++;
                }
            }

            if (count > 0) {
                Map<String, Set<String>> immutable = new HashMap<>(index.size());
                for (Map.Entry<String, Set<String>> e : index.entrySet()) {
                    immutable.put(e.getKey(), Set.copyOf(e.getValue()));
                }
                playerStages = Collections.unmodifiableMap(immutable);
                indexedSkinCount = count;
                status = (DragonSkins.skinLoader instanceof GiteeSkinLoader)
                        ? Status.CONNECTED_GITEE
                        : Status.CONNECTED_GITHUB;
            } else if (!REFRESHING.get()) {
                playerStages = Map.of();
                indexedSkinCount = 0;
            }
        } catch (Exception ignored) {
            // DragonSkins.USER_SKINS may be concurrently updated during initialization.
        }
    }

    public static void ensureInitializedAsync() {
        syncSnapshotFromDragonSkins();
        if (indexedSkinCount == 0 && status == Status.UNKNOWN) {
            triggerAsyncRefresh(false);
        }
    }

    public static void triggerAsyncRefresh(boolean force) {
        if (!REFRESHING.compareAndSet(false, true)) {
            return;
        }
        status = Status.CHECKING;
        CompletableFuture.runAsync(() -> {
            try {
                DragonSkins.init(force);
                syncSnapshotFromDragonSkins();
                if (indexedSkinCount == 0) {
                    status = Status.UNREACHABLE;
                }
                VisualRenderContext.invalidateHandlers();
            } catch (Exception e) {
                DragonSurvivalVisual.LOGGER.warn("Failed to refresh DragonSurvival online skin database", e);
                status = Status.UNREACHABLE;
            } finally {
                REFRESHING.set(false);
            }
        });
    }

    public static boolean hasOnlineSkin(String playerName) {
        if (playerName == null || playerName.isBlank()) {
            return false;
        }
        if (indexedSkinCount == 0 && !DragonSkins.USER_SKINS.isEmpty()) {
            syncSnapshotFromDragonSkins();
        }
        return playerStages.containsKey(playerName);
    }

    public static Optional<String> findBestStageFor(String playerName, String preferredStage) {
        if (playerName == null || playerName.isBlank()) {
            return Optional.empty();
        }
        Set<String> stages = playerStages.get(playerName);
        if (stages == null || stages.isEmpty()) {
            return Optional.empty();
        }
        if (preferredStage != null && stages.contains(preferredStage)) {
            return Optional.of(preferredStage);
        }
        for (String candidate : STAGE_PRIORITY) {
            if (stages.contains(candidate)) {
                return Optional.of(candidate);
            }
        }
        return stages.stream().findFirst();
    }
}
