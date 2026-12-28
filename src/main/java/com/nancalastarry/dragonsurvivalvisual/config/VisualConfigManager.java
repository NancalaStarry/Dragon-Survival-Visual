package com.nancalastarry.dragonsurvivalvisual.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.client.OnlineSkinRegistry;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class VisualConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type OVERRIDE_LIST_TYPE = new TypeToken<List<VisualProfile.NamedPlayerProfile>>() {
    }.getType();

    private static VisualProfile current = new VisualProfile();

    private VisualConfigManager() {
    }

    public static Path getConfigDir() {
        return FMLPaths.CONFIGDIR.get().resolve(DragonSurvivalVisual.MODID);
    }

    public static Path getConfigFile() {
        return getConfigDir().resolve("visual_profiles.json");
    }

    public static Path getListsDir() {
        Path dir = getConfigDir().resolve("lists");
        try {
            Files.createDirectories(dir);
        } catch (IOException ignored) {
        }
        return dir;
    }

    public static Path getPlayerListFile() {
        return getListsDir().resolve("player_list.json");
    }

    private static class LegacyOverrides {
        List<VisualProfile.NamedPlayerProfile> playerOverrides;
    }

    public static VisualProfile get() {
        return current;
    }

    public static void load() {
        try {
            Files.createDirectories(getConfigDir());
            Path file = getConfigFile();
            Path listFile = getPlayerListFile();
            boolean mainExists = Files.exists(file);
            boolean listExists = Files.exists(listFile);

            if (mainExists) {
                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    VisualProfile loaded = GSON.fromJson(reader, VisualProfile.class);
                    current = loaded != null ? loaded : new VisualProfile();
                }
            } else {
                current = new VisualProfile();
            }

            if (listExists) {
                current.playerOverrides = importOverridesFromFile(listFile).orElseGet(ArrayList::new);
            } else if (mainExists) {
                // One-time migration from legacy visual_profiles.json
                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    LegacyOverrides legacy = GSON.fromJson(reader, LegacyOverrides.class);
                    if (legacy != null && legacy.playerOverrides != null) {
                        current.playerOverrides = legacy.playerOverrides;
                    } else {
                        current.playerOverrides = new ArrayList<>();
                    }
                } catch (Exception ignored) {
                    current.playerOverrides = new ArrayList<>();
                }
                current.sanitize();
                save();
                return;
            } else {
                current.playerOverrides = new ArrayList<>();
                current.sanitize();
                save();
                return;
            }

            current.sanitize();
        } catch (Exception e) {
            DragonSurvivalVisual.LOGGER.error("Failed to load visual profiles, using defaults", e);
            current = new VisualProfile();
            current.sanitize();
        }
    }

    public static void applyAndSave(VisualProfile updated) {
        if (updated == null) return;
        updated.sanitize();
        current = updated.copy();
        save();
        VisualRenderContext.invalidateHandlers();
    }

    public static void save() {
        try {
            Files.createDirectories(getConfigDir());
            Path file = getConfigFile();
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(current, writer);
            }
            exportOverridesToFile(getPlayerListFile(), current.playerOverrides);
        } catch (IOException e) {
            DragonSurvivalVisual.LOGGER.error("Failed to save visual profiles", e);
        }
    }

    public static String exportOverridesJson(List<VisualProfile.NamedPlayerProfile> overrides) {
        List<VisualProfile.NamedPlayerProfile> cleaned = new ArrayList<>();
        if (overrides != null) {
            for (VisualProfile.NamedPlayerProfile np : overrides) {
                if (np != null && np.playerName != null && !np.playerName.trim().isEmpty()) {
                    VisualProfile.NamedPlayerProfile copy = np.copy();
                    copy.sanitize();
                    cleaned.add(copy);
                }
            }
        }
        return GSON.toJson(cleaned, OVERRIDE_LIST_TYPE);
    }

    public static void exportOverridesToFile(Path path, List<VisualProfile.NamedPlayerProfile> overrides) throws IOException {
        Path parent = path.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        String json = exportOverridesJson(overrides);
        Files.writeString(path, json, StandardCharsets.UTF_8);
    }

    public static Optional<List<VisualProfile.NamedPlayerProfile>> importOverridesFromFile(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            return Optional.empty();
        }
        try {
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            return importOverridesJson(raw);
        } catch (IOException e) {
            DragonSurvivalVisual.LOGGER.warn("Failed to read player override file {}", path, e);
            return Optional.empty();
        }
    }

    public static Optional<List<VisualProfile.NamedPlayerProfile>> importOverridesJson(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return Optional.empty();
        }
        try {
            List<VisualProfile.NamedPlayerProfile> parsed = GSON.fromJson(raw.trim(), OVERRIDE_LIST_TYPE);
            if (parsed == null) {
                return Optional.empty();
            }
            List<VisualProfile.NamedPlayerProfile> cleaned = new ArrayList<>();
            for (VisualProfile.NamedPlayerProfile np : parsed) {
                if (np != null && np.playerName != null && !np.playerName.trim().isEmpty()) {
                    np.sanitize();
                    cleaned.add(np);
                }
            }
            return Optional.of(cleaned);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public static Optional<VisualProfile.PlayerVisualProfile> resolveProfileFor(Player player) {
        if (player == null || !current.enabled) {
            return Optional.empty();
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && player.getUUID().equals(mc.player.getUUID())) {
            return Optional.of(current.selfProfile);
        }

        if (!current.showOtherPlayers) {
            return Optional.empty();
        }

        String name = player.getGameProfile() != null ? player.getGameProfile().getName() : "";
        if (name != null && !name.isEmpty()) {
            for (VisualProfile.NamedPlayerProfile override : current.playerOverrides) {
                if (override.playerName.equalsIgnoreCase(name)) {
                    return override.enabled ? Optional.of(override.profile) : Optional.empty();
                }
            }
        }

        if (current.autoShowOnlineSkinPlayers
                && name != null
                && !name.isEmpty()
                && OnlineSkinRegistry.hasOnlineSkin(name)) {
            VisualProfile.PlayerVisualProfile profile = VisualProfile.PlayerVisualProfile.defaultOther();
            OnlineSkinRegistry.findBestStageFor(name, profile.stage).ifPresent(stage -> profile.stage = stage);
            return Optional.of(profile);
        }

        return Optional.empty();
    }

    public static String getOnlineQueryName(Player player) {
        return player != null && player.getGameProfile() != null && player.getGameProfile().getName() != null
                ? player.getGameProfile().getName()
                : "";
    }
}
