package com.nancalastarry.dragonsurvivalvisual.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Scans and dynamically registers local PNG skins (and optional *_glow.png textures)
 * from config/dragonsurvivalvisual/skins/.
 */
public final class LocalSkinManager {
    private static final Map<String, CachedTexture> CACHE = new ConcurrentHashMap<>();
    private static List<String> cachedFileList = List.of();

    private LocalSkinManager() {
    }

    private record CachedTexture(ResourceLocation location, boolean exists) {
    }

    public static Path getSkinsDir() {
        return VisualConfigManager.getConfigDir().resolve("skins");
    }

    public static void init() {
        try {
            Files.createDirectories(getSkinsDir());
        } catch (IOException e) {
            DragonSurvivalVisual.LOGGER.error("Failed to create local skins directory", e);
        }
        scanSkins();
    }

    public static List<String> scanSkins() {
        Path dir = getSkinsDir();
        List<String> files = new ArrayList<>();
        try {
            Files.createDirectories(dir);
            try (Stream<Path> stream = Files.list(dir)) {
                stream.filter(Files::isRegularFile)
                        .map(p -> p.getFileName().toString())
                        .filter(name -> {
                            String lower = name.toLowerCase(Locale.ROOT);
                            return lower.endsWith(".png") && !lower.endsWith("_glow.png");
                        })
                        .sorted(Comparator.comparing(s -> s.toLowerCase(Locale.ROOT)))
                        .forEach(files::add);
            }
        } catch (IOException e) {
            DragonSurvivalVisual.LOGGER.error("Failed to scan local skins directory {}", dir, e);
        }
        cachedFileList = List.copyOf(files);
        return cachedFileList;
    }

    public static List<String> getAvailableSkins() {
        return cachedFileList;
    }

    public static ResourceLocation getSkinTexture(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return null;
        }
        return loadOrGetCached(fileName.trim());
    }

    public static ResourceLocation getGlowTexture(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return null;
        }
        String trimmed = fileName.trim();
        int dot = trimmed.lastIndexOf('.');
        String glowName = dot > 0
                ? trimmed.substring(0, dot) + "_glow" + trimmed.substring(dot)
                : trimmed + "_glow.png";
        return loadOrGetCached(glowName);
    }

    public static void clearCache() {
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.isSameThread()) {
            TextureManager tm = mc.getTextureManager();
            for (CachedTexture ct : CACHE.values()) {
                if (ct.exists && ct.location != null) {
                    tm.release(ct.location);
                }
            }
        }
        CACHE.clear();
        scanSkins();
    }

    private static ResourceLocation loadOrGetCached(String fileName) {
        // Prevent path traversal
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            return null;
        }

        CachedTexture cached = CACHE.get(fileName);
        if (cached != null) {
            return cached.location;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc == null || !mc.isSameThread()) {
            return null;
        }

        Path path = getSkinsDir().resolve(fileName);
        boolean exists = Files.isRegularFile(path);
        if (!exists) {
            CACHE.put(fileName, new CachedTexture(null, false));
            return null;
        }

        String sanitized = fileName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
        ResourceLocation loc = ResourceLocation.fromNamespaceAndPath(
                DragonSurvivalVisual.MODID, "local_skin/" + sanitized);

        try (InputStream in = Files.newInputStream(path)) {
            NativeImage image = NativeImage.read(in);
            DynamicTexture texture = new DynamicTexture(image);
            mc.getTextureManager().register(loc, texture);
            CACHE.put(fileName, new CachedTexture(loc, true));
            return loc;
        } catch (Exception e) {
            DragonSurvivalVisual.LOGGER.warn("Failed to load local skin PNG {}: {}", fileName, e.getMessage());
            CACHE.put(fileName, new CachedTexture(null, true));
            return null;
        }
    }
}
