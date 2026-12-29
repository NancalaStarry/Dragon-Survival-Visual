package com.nancalastarry.dragonsurvivalvisual.client;

import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.fml.ModList;
import net.neoforged.fml.jarcontents.JarContents;
import net.neoforged.neoforgespi.language.IModFileInfo;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.locating.IModFile;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Discovers third-party Dragon Survival addon namespaces for the opt-in
 * experimental addon channel bypass config option.
 */
public final class DragonAddonRegistry {
    private static final Set<String> EXCLUDED_NAMESPACES = Set.of(
            "dragonsurvival",
            "dragonsurvivalvisual",
            "minecraft",
            "neoforge",
            "geckolib"
    );

    private static volatile Set<String> cachedNamespaces = null;
    private static volatile boolean loggedDiscovery = false;
    private static volatile Boolean startupBypassEnabled = null;
    private static final ThreadLocal<Boolean> REMOTE_COMPONENT_UPDATE_ACTIVE =
            ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final Set<String> LOGGED_MISSING_COMPONENTS = ConcurrentHashMap.newKeySet();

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

    public static boolean isRemoteComponentUpdateActive() {
        return Boolean.TRUE.equals(REMOTE_COMPONENT_UPDATE_ACTIVE.get());
    }

    public static void setRemoteComponentUpdateActive(boolean active) {
        if (active) {
            REMOTE_COMPONENT_UPDATE_ACTIVE.set(Boolean.TRUE);
        } else {
            REMOTE_COMPONENT_UPDATE_ACTIVE.remove();
        }
    }

    private static boolean isAllowVanillaServersEnabled() {
        try {
            return BridgeConfig.ALLOW_VANILLA_SERVERS.get();
        } catch (Exception ignored) {
            return false;
        }
    }

    private static boolean isMissingRegistryLookupException(IllegalStateException e) {
        String msg = e != null ? e.getMessage() : null;
        return msg != null && (msg.startsWith("Missing element ")
                || msg.startsWith("Missing tag ")
                || (msg.startsWith("Registry ") && msg.endsWith(" not found")));
    }

    public static boolean shouldSkipMissingRegistryComponent(ResourceKey<?> ownerKey, IllegalStateException e) {
        if (!isRemoteComponentUpdateActive()
                || !isAllowVanillaServersEnabled()
                || !isMissingRegistryLookupException(e)) {
            return false;
        }
        if (ownerKey == null || ownerKey.identifier() == null) {
            return false;
        }
        String namespace = ownerKey.identifier().getNamespace();
        boolean allowed = "dragonsurvival".equals(namespace)
                || (isExperimentalAddonBypassEnabled() && isDragonSurvivalAddonNamespace(namespace));
        if (!allowed) {
            return false;
        }
        String dedupKey = ownerKey.identifier() + "|" + e.getMessage();
        if (LOGGED_MISSING_COMPONENTS.add(dedupKey)) {
            DragonSurvivalVisual.LOGGER.warn(
                    "Skipping missing remote dynamic-registry component for {} ({})",
                    ownerKey.identifier(),
                    e.getMessage()
            );
        }
        return true;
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
                    JarContents contents = modFile.getContents();
                    if (contents == null) {
                        continue;
                    }
                    boolean[] hasDsData = {false};
                    try {
                        contents.visitContent("data", (relPath, resource) -> {
                            if (relPath == null) {
                                return;
                            }
                            String normalized = relPath.replace('\\', '/');
                            if (normalized.startsWith("/")) {
                                normalized = normalized.substring(1);
                            }
                            if (!normalized.endsWith(".json")) {
                                return;
                            }
                            if (normalized.startsWith("data/")) {
                                normalized = normalized.substring(5);
                            }
                            int firstSlash = normalized.indexOf('/');
                            if (firstSlash <= 0) {
                                return;
                            }
                            String ns = normalized.substring(0, firstSlash);
                            if (!Identifier.isValidNamespace(ns)) {
                                return;
                            }
                            String rest = normalized.substring(firstSlash + 1);
                            if (rest.startsWith("dragonsurvival/dragon_species/")
                                    || rest.startsWith("dragonsurvival/dragon_body/")
                                    || rest.startsWith("dragonsurvival/dragon_stage/")
                                    || rest.startsWith("dragonsurvival/dragon_ability/")
                                    || rest.startsWith("data_maps/dragonsurvival/")) {
                                hasDsData[0] = true;
                                if (!EXCLUDED_NAMESPACES.contains(ns)) {
                                    found.add(ns);
                                }
                            }
                        });
                    } catch (Exception ignored) {
                    }
                    if (hasDsData[0]) {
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
}
