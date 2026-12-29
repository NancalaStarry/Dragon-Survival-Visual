package com.nancalastarry.dragonsurvivalvisual.client;

import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.forgespi.language.IModInfo;
import net.minecraftforge.forgespi.locating.IModFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Discovers third-party Dragon Survival addon namespaces for the opt-in
 * experimental addon channel bypass config option.
 */
public final class DragonAddonRegistry {
    private static final Set<String> EXCLUDED_NAMESPACES = Set.of(
            "dragonsurvival",
            "dragonsurvivalvisual",
            "minecraft",
            "forge",
            "geckolib"
    );

    private static final List<String> DS_DATA_SUBDIRS = List.of(
            "dragonsurvival/dragon_species",
            "dragonsurvival/dragon_body",
            "dragonsurvival/dragon_stage",
            "dragonsurvival/dragon_ability",
            "data_maps/dragonsurvival"
    );

    private static volatile Set<String> cachedNamespaces = null;
    private static volatile boolean loggedDiscovery = false;
    private static volatile Boolean startupBypassEnabled = null;

    private DragonAddonRegistry() {
    }

    public static boolean wasBypassEnabledAtStartup() {
        Boolean captured = startupBypassEnabled;
        if (captured == null) {
            captured = isExperimentalAddonBypassEnabled();
            startupBypassEnabled = captured;
        }
        return captured;
    }

    public static boolean isExperimentalAddonBypassEnabled() {
        try {
            return BridgeConfig.EXPERIMENTAL_BYPASS_ADDON_CHANNELS.get();
        } catch (Exception ignored) {
            return false;
        }
    }

    public static boolean isDragonSurvivalAddonNamespace(String namespace) {
        if (namespace == null || namespace.isEmpty() || EXCLUDED_NAMESPACES.contains(namespace)) {
            return false;
        }
        return getAddonNamespaces().contains(namespace);
    }

    public static Set<String> getAddonNamespaces() {
        Set<String> existing = cachedNamespaces;
        if (existing != null) {
            return existing;
        }
        synchronized (DragonAddonRegistry.class) {
            if (cachedNamespaces != null) {
                return cachedNamespaces;
            }
            Set<String> found = new LinkedHashSet<>();
            ModList modList = ModList.get();
            if (modList == null) {
                return Set.of();
            }

            // Source 1: Mods declaring a dependency on "dragonsurvival"
            try {
                for (IModInfo modInfo : modList.getMods()) {
                    String modId = modInfo.getModId();
                    if (modId == null || EXCLUDED_NAMESPACES.contains(modId)) {
                        continue;
                    }
                    for (IModInfo.ModVersion dep : modInfo.getDependencies()) {
                        if ("dragonsurvival".equals(dep.getModId())) {
                            found.add(modId);
                            break;
                        }
                    }
                }
            } catch (Exception e) {
                DragonSurvivalVisual.LOGGER.warn("Failed to inspect mod dependencies for Dragon Survival addons", e);
            }

            // Source 2: Mod jars containing dragonsurvival data definitions (species, body, stage, ability, data maps)
            try {
                for (IModFileInfo fileInfo : modList.getModFiles()) {
                    IModFile modFile = fileInfo.getFile();
                    if (modFile == null) {
                        continue;
                    }
                    boolean isBuiltInJar = false;
                    for (IModInfo info : modFile.getModInfos()) {
                        String id = info.getModId();
                        if ("dragonsurvival".equals(id) || "dragonsurvivalvisual".equals(id)) {
                            isBuiltInJar = true;
                            break;
                        }
                    }
                    if (isBuiltInJar) {
                        continue;
                    }
                    Path dataRoot = modFile.findResource("data");
                    if (dataRoot == null || !Files.isDirectory(dataRoot)) {
                        continue;
                    }
                    boolean hasDsData = false;
                    try (Stream<Path> namespaces = Files.list(dataRoot)) {
                        for (Path nsPath : namespaces.toList()) {
                            if (!Files.isDirectory(nsPath)) {
                                continue;
                            }
                            String ns = stripSlash(nsPath.getFileName().toString());
                            if (ns.isEmpty() || !ResourceLocation.isValidNamespace(ns)) {
                                continue;
                            }
                            for (String subDir : DS_DATA_SUBDIRS) {
                                Path target = nsPath.resolve(subDir);
                                if (containsJsonFile(target)) {
                                    hasDsData = true;
                                    if (!EXCLUDED_NAMESPACES.contains(ns)) {
                                        found.add(ns);
                                    }
                                    break;
                                }
                            }
                        }
                    } catch (Exception ignored) {
                    }
                    if (hasDsData) {
                        for (IModInfo info : modFile.getModInfos()) {
                            String id = info.getModId();
                            if (id != null && !id.isEmpty() && !EXCLUDED_NAMESPACES.contains(id)) {
                                found.add(id);
                            }
                        }
                    }
                }
            } catch (Exception e) {
                DragonSurvivalVisual.LOGGER.warn("Failed to scan data namespaces for Dragon Survival addons", e);
            }

            Set<String> immutable = Collections.unmodifiableSet(found);
            cachedNamespaces = immutable;

            if (!loggedDiscovery && !immutable.isEmpty() && isExperimentalAddonBypassEnabled()) {
                loggedDiscovery = true;
                DragonSurvivalVisual.LOGGER.info(
                        "Experimental addon channel bypass is ENABLED. Discovered Dragon Survival addon namespaces: {}",
                        immutable
                );
            }
            return immutable;
        }
    }

    private static boolean containsJsonFile(Path dir) {
        if (dir == null || !Files.isDirectory(dir)) {
            return false;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            return walk.anyMatch(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(".json"));
        } catch (Exception ignored) {
            return false;
        }
    }

    private static String stripSlash(String name) {
        if (name == null) {
            return "";
        }
        return name.replace("/", "").replace("\\", "");
    }
}
