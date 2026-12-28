package com.nancalastarry.dragonsurvivalvisual.client;

import by.dragonsurvivalteam.dragonsurvival.DragonSurvival;
import by.dragonsurvivalteam.dragonsurvival.common.codecs.ManaHandling;
import by.dragonsurvivalteam.dragonsurvival.common.codecs.MiscCodecs;
import by.dragonsurvivalteam.dragonsurvival.common.codecs.MiscResources;
import by.dragonsurvivalteam.dragonsurvival.common.codecs.StageResources;
import by.dragonsurvivalteam.dragonsurvival.registry.attachments.ClawInventoryData;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.BuiltInDragonSpecies;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.DragonSpecies;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.body.DragonBodies;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.body.DragonBody;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.body.emotes.DragonEmote;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.body.emotes.DragonEmoteSet;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.body.emotes.DragonEmoteSets;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.stage.DragonStage;
import by.dragonsurvivalteam.dragonsurvival.registry.dragon.stage.DragonStages;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.nancalastarry.dragonsurvivalvisual.DragonSurvivalVisual;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.forgespi.locating.IModFile;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Dynamically scans all loaded mod jars for DragonSurvival species, bodies, stages,
 * stage_resources, and body_icons so both built-in dragons and third-party DragonSurvival
 * addons (e.g. Wing Kirin) work offline on vanilla servers without hardcoding or asset copying.
 */
public final class VisualDragonFactory {
    private static final List<String> BUILT_IN_SPECIES_ORDER = List.of(
            "dragonsurvival:cave_dragon",
            "dragonsurvival:forest_dragon",
            "dragonsurvival:sea_dragon"
    );
    private static final List<String> BUILT_IN_BODY_ORDER = List.of(
            "dragonsurvival:center",
            "dragonsurvival:north",
            "dragonsurvival:south",
            "dragonsurvival:east",
            "dragonsurvival:west"
    );
    private static final List<String> DEFAULT_STAGE_ORDER = List.of(
            "dragonsurvival:newborn",
            "dragonsurvival:young",
            "dragonsurvival:adult"
    );
    private static final List<String> DEFAULT_WING_BONES = List.of(
            "WingLeft", "WingRight", "SmallWingLeft", "SmallWingRight"
    );

    private static volatile boolean loaded = false;

    private static final Map<ResourceLocation, Holder.Reference<DragonEmoteSet>> EMOTE_SETS = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Holder.Reference<DragonStage>> STAGES = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Holder.Reference<DragonBody>> BODIES = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Holder.Reference<DragonSpecies>> SPECIES = new LinkedHashMap<>();

    private static final Map<ResourceLocation, Map<ResourceKey<DragonStage>, StageResources.StageResource>> STAGE_RESOURCES = new LinkedHashMap<>();
    private static final Map<ResourceLocation, Map<ResourceKey<DragonSpecies>, ResourceLocation>> BODY_ICONS = new LinkedHashMap<>();

    private static List<String> orderedSpeciesIds = List.of();
    private static MiscCodecs.Bounds globalGrowthBounds = new MiscCodecs.Bounds(10.0, 60.0);
    private static Holder<DragonEmoteSet> emptyEmoteSet;

    private VisualDragonFactory() {
    }

    private static Holder<DragonEmoteSet> getDefaultEmoteSet() {
        Holder.Reference<DragonEmoteSet> def = EMOTE_SETS.get(DragonEmoteSets.DEFAULT_EMOTES.location());
        return def != null ? def : getEmptyEmoteSet();
    }

    private static Holder<DragonEmoteSet> getEmptyEmoteSet() {
        if (emptyEmoteSet == null) {
            emptyEmoteSet = VisualHolder.create(DragonEmoteSets.DEFAULT_EMOTES, new DragonEmoteSet(List.of()));
        }
        return emptyEmoteSet;
    }

    public static ResourceLocation normalizeId(String raw, String fallbackPath) {
        if (raw == null || raw.isBlank()) {
            return DragonSurvival.res(fallbackPath);
        }
        String trimmed = raw.trim();
        if (trimmed.indexOf(':') < 0) {
            return DragonSurvival.res(trimmed);
        }
        ResourceLocation parsed = ResourceLocation.tryParse(trimmed);
        return parsed != null ? parsed : DragonSurvival.res(fallbackPath);
    }

    public static void ensureLoaded() {
        if (loaded) {
            return;
        }
        synchronized (VisualDragonFactory.class) {
            if (loaded) {
                return;
            }
            EMOTE_SETS.clear();
            STAGES.clear();
            BODIES.clear();
            SPECIES.clear();
            STAGE_RESOURCES.clear();
            BODY_ICONS.clear();

            // Seed built-in defaults first so rendering always works even if scanning hits an issue.
            seedFallbackStages();
            seedFallbackBodies();
            seedFallbackSpecies();

            try {
                scanAllLoadedMods();
            } catch (Exception e) {
                DragonSurvivalVisual.LOGGER.warn("Failed to scan DragonSurvival addon data from loaded mods", e);
            }

            rebuildOrderingAndBounds();
            loaded = true;
        }
    }

    private static void seedFallbackStages() {
        STAGES.put(DragonStages.newborn.location(), VisualHolder.create(DragonStages.newborn, DragonStages.newborn()));
        STAGES.put(DragonStages.young.location(), VisualHolder.create(DragonStages.young, DragonStages.young()));
        STAGES.put(DragonStages.adult.location(), VisualHolder.create(DragonStages.adult, DragonStages.adult()));
    }

    private static void seedFallbackBodies() {
        addFallbackBody(DragonBodies.CENTER, 2.0, 1.8, 0.83333333, true);
        addFallbackBody(DragonBodies.NORTH, 1.1, 0.99, 0.5, false);
        addFallbackBody(DragonBodies.SOUTH, 2.0, 1.8, 0.83333333, false);
        addFallbackBody(DragonBodies.EAST, 2.0, 1.8, 0.83333333, false);
        addFallbackBody(DragonBodies.WEST, 2.0, 1.8, 0.83333333, false);
    }

    private static void addFallbackBody(ResourceKey<DragonBody> key, double height, double eyeHeight, double crouchRatio, boolean isDefault) {
        String path = key.location().getPath();
        DragonBody body = new DragonBody(
                isDefault,
                Optional.empty(),
                List.of(),
                true,
                DragonBody.DEFAULT_MODEL,
                new DragonBody.TextureSize(512, 512),
                DragonSurvival.res("dragon_" + path),
                Optional.of(DragonSurvival.res("textures/gui/custom/body/" + path + "/default.png")),
                DEFAULT_WING_BONES,
                getEmptyEmoteSet(),
                DragonBody.ScalingProportions.of(0.6, height, eyeHeight, 1.0, 1.0),
                crouchRatio,
                Optional.empty(),
                0.0,
                false,
                false
        );
        BODIES.put(key.location(), VisualHolder.create(key, body));
    }

    private static void seedFallbackSpecies() {
        addFallbackSpecies(BuiltInDragonSpecies.CAVE_DRAGON, ClawInventoryData.Slot.PICKAXE);
        addFallbackSpecies(BuiltInDragonSpecies.FOREST_DRAGON, ClawInventoryData.Slot.AXE);
        addFallbackSpecies(BuiltInDragonSpecies.SEA_DRAGON, ClawInventoryData.Slot.SHOVEL);
    }

    private static void addFallbackSpecies(ResourceKey<DragonSpecies> key, ClawInventoryData.Slot clawSlot) {
        MiscResources misc = defaultMiscResources(clawSlot);
        DragonSpecies species = new DragonSpecies(
                Optional.empty(),
                Optional.empty(),
                ManaHandling.NONE,
                Optional.of(buildDefaultStageSet()),
                buildDefaultBodySet(),
                HolderSet.direct(),
                HolderSet.direct(),
                misc
        );
        SPECIES.put(key.location(), VisualHolder.create(key, species));
    }

    private static MiscResources defaultMiscResources(ClawInventoryData.Slot clawSlot) {
        return new MiscResources(
                Optional.empty(),
                Optional.empty(),
                DragonSurvival.MISSING_TEXTURE,
                DragonSurvival.MISSING_TEXTURE,
                MiscResources.HoverIcon.DEFAULT_LEFT,
                MiscResources.HoverIcon.DEFAULT_RIGHT,
                new MiscResources.FillIcon(DragonSurvival.MISSING_TEXTURE, DragonSurvival.MISSING_TEXTURE),
                new MiscResources.FoodTooltip(MiscResources.FoodTooltip.DEFAULT_FOOD_TOOLTIP_FONT, "", "", Optional.empty()),
                TextColor.fromRgb(0xFFFFFF),
                TextColor.fromRgb(0xFFFFFF),
                clawSlot,
                Optional.empty()
        );
    }

    private static HolderSet<DragonStage> buildDefaultStageSet() {
        List<Holder<DragonStage>> list = new ArrayList<>();
        for (String idStr : DEFAULT_STAGE_ORDER) {
            Holder.Reference<DragonStage> h = STAGES.get(new ResourceLocation(idStr));
            if (h != null) {
                list.add(h);
            }
        }
        return HolderSet.direct(list);
    }

    private static HolderSet<DragonBody> buildDefaultBodySet() {
        List<Holder<DragonBody>> list = new ArrayList<>();
        for (String idStr : BUILT_IN_BODY_ORDER) {
            Holder.Reference<DragonBody> h = BODIES.get(new ResourceLocation(idStr));
            if (h != null) {
                list.add(h);
            }
        }
        if (list.isEmpty()) {
            list.addAll(BODIES.values());
        }
        return HolderSet.direct(list);
    }

    private record ScannedJson(ResourceLocation id, JsonObject json) {
    }

    private static void scanAllLoadedMods() {
        List<ScannedJson> emoteSetFiles = new ArrayList<>();
        List<ScannedJson> stageFiles = new ArrayList<>();
        List<ScannedJson> bodyFiles = new ArrayList<>();
        List<ScannedJson> speciesFiles = new ArrayList<>();
        List<JsonObject> stageResourceFiles = new ArrayList<>();
        List<JsonObject> bodyIconFiles = new ArrayList<>();

        ModList modList = ModList.get();
        if (modList == null) {
            return;
        }

        for (IModFileInfo fileInfo : modList.getModFiles()) {
            IModFile modFile = fileInfo.getFile();
            if (modFile == null) {
                continue;
            }
            Path dataRoot = modFile.findResource("data");
            if (dataRoot == null || !Files.isDirectory(dataRoot)) {
                continue;
            }

            try (Stream<Path> namespaces = Files.list(dataRoot)) {
                for (Path nsPath : namespaces.toList()) {
                    if (!Files.isDirectory(nsPath)) {
                        continue;
                    }
                    String ns = stripSlash(nsPath.getFileName().toString());
                    if (ns.isEmpty() || !ResourceLocation.isValidNamespace(ns)) {
                        continue;
                    }

                    collectRegistryJsons(ns, nsPath.resolve("dragonsurvival/dragon_emote_set"), emoteSetFiles);
                    collectRegistryJsons(ns, nsPath.resolve("dragonsurvival/dragon_stage"), stageFiles);
                    collectRegistryJsons(ns, nsPath.resolve("dragonsurvival/dragon_body"), bodyFiles);
                    collectRegistryJsons(ns, nsPath.resolve("dragonsurvival/dragon_species"), speciesFiles);

                    readJsonIfExists(nsPath.resolve("data_maps/dragonsurvival/dragon_species/stage_resources.json"))
                            .ifPresent(stageResourceFiles::add);
                    readJsonIfExists(nsPath.resolve("data_maps/dragonsurvival/dragon_body/body_icons.json"))
                            .ifPresent(bodyIconFiles::add);
                }
            } catch (IOException ignored) {
            }
        }

        // Pass 0: Emote sets
        for (ScannedJson entry : emoteSetFiles) {
            parseEmoteSet(entry.id, entry.json).ifPresent(holder -> EMOTE_SETS.put(entry.id, holder));
        }

        // Pass 1: Stages
        for (ScannedJson entry : stageFiles) {
            parseStage(entry.id, entry.json).ifPresent(holder -> STAGES.put(entry.id, holder));
        }

        // Pass 2: Bodies
        for (ScannedJson entry : bodyFiles) {
            parseBody(entry.id, entry.json).ifPresent(holder -> BODIES.put(entry.id, holder));
        }

        // Pass 3: Species (referencing stages and bodies from Passes 1 & 2)
        for (ScannedJson entry : speciesFiles) {
            parseSpecies(entry.id, entry.json).ifPresent(holder -> SPECIES.put(entry.id, holder));
        }

        // Pass 4: DataMaps (merge across all mods so addons extend DragonSurvival entries)
        for (JsonObject obj : stageResourceFiles) {
            mergeStageResources(obj);
        }
        for (JsonObject obj : bodyIconFiles) {
            mergeBodyIcons(obj);
        }
    }

    private static void collectRegistryJsons(String ns, Path dir, List<ScannedJson> out) {
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            List<Path> files = walk.filter(Files::isRegularFile)
                    .filter(p -> p.toString().toLowerCase(Locale.ROOT).endsWith(".json"))
                    .sorted(Comparator.comparing(Path::toString))
                    .toList();
            for (Path file : files) {
                Path rel = dir.relativize(file);
                String relStr = rel.toString().replace('\\', '/');
                if (relStr.endsWith(".json")) {
                    relStr = relStr.substring(0, relStr.length() - 5);
                }
                ResourceLocation id = new ResourceLocation(ns, relStr);
                if (id == null) {
                    continue;
                }
                readJsonIfExists(file).ifPresent(obj -> out.add(new ScannedJson(id, obj)));
            }
        } catch (IOException ignored) {
        }
    }

    private static Optional<JsonObject> readJsonIfExists(Path file) {
        if (file == null || !Files.isRegularFile(file)) {
            return Optional.empty();
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement el = JsonParser.parseReader(reader);
            if (el != null && el.isJsonObject()) {
                return Optional.of(el.getAsJsonObject());
            }
        } catch (Exception ignored) {
        }
        return Optional.empty();
    }

    private static Optional<Holder.Reference<DragonEmoteSet>> parseEmoteSet(ResourceLocation id, JsonObject json) {
        try {
            List<DragonEmote> emotes = new ArrayList<>();
            if (json.has("emotes") && json.get("emotes").isJsonArray()) {
                for (JsonElement el : json.getAsJsonArray("emotes")) {
                    if (!el.isJsonObject()) {
                        continue;
                    }
                    JsonObject obj = el.getAsJsonObject();
                    if (!obj.has("animation_key") || !obj.get("animation_key").isJsonPrimitive()) {
                        continue;
                    }
                    String animKey = obj.get("animation_key").getAsString();
                    Optional<String> translationOverride = obj.has("translation_override") && obj.get("translation_override").isJsonPrimitive()
                            ? Optional.of(obj.get("translation_override").getAsString())
                            : Optional.empty();
                    double speed = getDouble(obj, "speed", DragonEmote.DEFAULT_SPEED);
                    int duration = getInt(obj, "duration", DragonEmote.NO_DURATION);
                    boolean loops = getBoolean(obj, "loops", false);
                    boolean blend = getBoolean(obj, "blend", false);
                    boolean locksHead = getBoolean(obj, "locks_head", false);
                    boolean locksTail = getBoolean(obj, "locks_tail", false);
                    boolean thirdPerson = getBoolean(obj, "third_person", false);
                    boolean canMove = getBoolean(obj, "can_move", false);

                    Optional<DragonEmote.Sound> sound = Optional.empty();
                    if (obj.has("sound") && obj.get("sound").isJsonObject()) {
                        JsonObject sObj = obj.getAsJsonObject("sound");
                        if (sObj.has("sound_event") && sObj.get("sound_event").isJsonPrimitive()) {
                            ResourceLocation soundId = ResourceLocation.tryParse(sObj.get("sound_event").getAsString());
                            if (soundId != null) {
                                Optional<SoundEvent> se = BuiltInRegistries.SOUND_EVENT.getOptional(soundId);
                                if (se.isPresent()) {
                                    float volume = (float) getDouble(sObj, "volume", DragonEmote.Sound.DEFAULT_VOLUME);
                                    float pitch = (float) getDouble(sObj, "pitch", DragonEmote.Sound.DEFAULT_PITCH);
                                    int interval = getInt(sObj, "interval", 20);
                                    sound = Optional.of(new DragonEmote.Sound(se.get(), volume, pitch, interval));
                                }
                            }
                        }
                    }

                    emotes.add(new DragonEmote(
                            animKey,
                            translationOverride,
                            speed,
                            duration,
                            loops,
                            blend,
                            locksHead,
                            locksTail,
                            thirdPerson,
                            canMove,
                            sound
                    ));
                }
            }
            ResourceKey<DragonEmoteSet> key = ResourceKey.create(DragonEmoteSet.REGISTRY, id);
            return Optional.of(VisualHolder.create(key, new DragonEmoteSet(List.copyOf(emotes))));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private static Optional<Holder.Reference<DragonStage>> parseStage(ResourceLocation id, JsonObject json) {
        try {
            boolean isDefault = getBoolean(json, "is_default", false);
            double min = 10.0;
            double max = 25.0;
            if (json.has("growth_range") && json.get("growth_range").isJsonObject()) {
                JsonObject gr = json.getAsJsonObject("growth_range");
                min = getDouble(gr, "min", min);
                max = getDouble(gr, "max", Math.max(min, max));
            }
            if (max < min) {
                max = min;
            }
            int ticksUntilGrown = getInt(json, "ticks_until_grown", 0);
            DragonStage stage = new DragonStage(
                    isDefault,
                    new MiscCodecs.Bounds(min, max),
                    ticksUntilGrown,
                    List.of(),
                    List.of(),
                    Optional.empty(),
                    Optional.empty()
            );
            ResourceKey<DragonStage> key = ResourceKey.create(DragonStage.REGISTRY, id);
            return Optional.of(VisualHolder.create(key, stage));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private static Optional<Holder.Reference<DragonBody>> parseBody(ResourceLocation id, JsonObject json) {
        try {
            boolean isDefault = getBoolean(json, "is_default", false);
            ResourceLocation model = getResLoc(json, "model", DragonBody.DEFAULT_MODEL);
            int texW = 512;
            int texH = 512;
            if (json.has("texture_size") && json.get("texture_size").isJsonObject()) {
                JsonObject ts = json.getAsJsonObject("texture_size");
                texW = Math.max(1, getInt(ts, "width", texW));
                texH = Math.max(1, getInt(ts, "height", texH));
            }
            ResourceLocation animation = getResLoc(json, "animation", DragonSurvival.res("dragon_" + id.getPath()));
            Optional<ResourceLocation> defaultIcon = json.has("default_icon")
                    ? Optional.ofNullable(ResourceLocation.tryParse(json.get("default_icon").getAsString()))
                    : Optional.of(DragonSurvival.res("textures/gui/custom/body/" + id.getPath() + "/default.png"));

            List<String> wings = DEFAULT_WING_BONES;
            String wingKey = json.has("bones_to_hide_for_toggle") ? "bones_to_hide_for_toggle" : "wings";
            if (json.has(wingKey) && json.get(wingKey).isJsonArray()) {
                List<String> parsedWings = new ArrayList<>();
                for (JsonElement el : json.getAsJsonArray(wingKey)) {
                    if (el.isJsonPrimitive()) {
                        parsedWings.add(el.getAsString());
                    }
                }
                if (!parsedWings.isEmpty()) {
                    wings = List.copyOf(parsedWings);
                }
            }

            double width = 0.6;
            double height = 2.0;
            double eyeHeight = 1.8;
            if (json.has("scaling_proportions") && json.get("scaling_proportions").isJsonObject()) {
                JsonObject sp = json.getAsJsonObject("scaling_proportions");
                width = getDouble(sp, "width", width);
                height = getDouble(sp, "height", height);
                eyeHeight = getDouble(sp, "eye_height", eyeHeight);
            }
            double crouchRatio = getDouble(json, "crouch_height_ratio", 0.83333333);

            Holder<DragonEmoteSet> emotes = getDefaultEmoteSet();
            if (json.has("emotes") && json.get("emotes").isJsonPrimitive()) {
                ResourceLocation emoteSetId = ResourceLocation.tryParse(json.get("emotes").getAsString());
                if (emoteSetId != null && EMOTE_SETS.containsKey(emoteSetId)) {
                    emotes = EMOTE_SETS.get(emoteSetId);
                }
            }

            DragonBody body = new DragonBody(
                    isDefault,
                    Optional.empty(),
                    List.of(),
                    true, // Always allow toggling wings in pure-visual mode
                    model,
                    new DragonBody.TextureSize(texW, texH),
                    animation,
                    defaultIcon,
                    wings,
                    emotes,
                    DragonBody.ScalingProportions.of(width, height, eyeHeight, 1.0, 1.0),
                    crouchRatio,
                    Optional.empty(),
                    0.0,
                    false,
                    false
            );
            ResourceKey<DragonBody> key = ResourceKey.create(DragonBody.REGISTRY, id);
            return Optional.of(VisualHolder.create(key, body));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private static Optional<Holder.Reference<DragonSpecies>> parseSpecies(ResourceLocation id, JsonObject json) {
        try {
            List<Holder<DragonBody>> bodyList = new ArrayList<>();
            if (json.has("bodies") && json.get("bodies").isJsonArray()) {
                for (JsonElement el : json.getAsJsonArray("bodies")) {
                    if (!el.isJsonPrimitive()) {
                        continue;
                    }
                    ResourceLocation bodyId = ResourceLocation.tryParse(el.getAsString());
                    if (bodyId != null) {
                        Holder.Reference<DragonBody> bh = BODIES.get(bodyId);
                        if (bh != null) {
                            bodyList.add(bh);
                        }
                    }
                }
            }
            HolderSet<DragonBody> bodySet = bodyList.isEmpty() ? buildDefaultBodySet() : HolderSet.direct(bodyList);

            Optional<HolderSet<DragonStage>> stageSet = Optional.empty();
            if (json.has("custom_stage_progression") && json.get("custom_stage_progression").isJsonArray()) {
                List<Holder<DragonStage>> stageList = new ArrayList<>();
                for (JsonElement el : json.getAsJsonArray("custom_stage_progression")) {
                    if (!el.isJsonPrimitive()) {
                        continue;
                    }
                    ResourceLocation stageId = ResourceLocation.tryParse(el.getAsString());
                    if (stageId != null) {
                        Holder.Reference<DragonStage> sh = STAGES.get(stageId);
                        if (sh != null) {
                            stageList.add(sh);
                        }
                    }
                }
                if (!stageList.isEmpty()) {
                    stageSet = Optional.of(HolderSet.direct(stageList));
                }
            }
            if (stageSet.isEmpty()) {
                stageSet = Optional.of(buildDefaultStageSet());
            }

            MiscResources misc = parseMiscResources(json);
            DragonSpecies species = new DragonSpecies(
                    Optional.empty(),
                    Optional.empty(),
                    ManaHandling.NONE,
                    stageSet,
                    bodySet,
                    HolderSet.direct(),
                    HolderSet.direct(),
                    misc
            );
            ResourceKey<DragonSpecies> key = ResourceKey.create(DragonSpecies.REGISTRY, id);
            return Optional.of(VisualHolder.create(key, species));
        } catch (Exception ignored) {
            return Optional.empty();
        }
    }

    private static MiscResources parseMiscResources(JsonObject speciesJson) {
        if (!speciesJson.has("misc_resources") || !speciesJson.get("misc_resources").isJsonObject()) {
            return defaultMiscResources(ClawInventoryData.Slot.PICKAXE);
        }
        JsonObject mr = speciesJson.getAsJsonObject("misc_resources");
        ResourceLocation altarBanner = getResLoc(mr, "altar_banner", DragonSurvival.MISSING_TEXTURE);
        ResourceLocation castBar = getResLoc(mr, "ability_bar", DragonSurvival.MISSING_TEXTURE);
        MiscResources.HoverIcon leftArrow = parseHoverIcon(mr, "growth_left_arrow", MiscResources.HoverIcon.DEFAULT_LEFT);
        MiscResources.HoverIcon rightArrow = parseHoverIcon(mr, "growth_right_arrow", MiscResources.HoverIcon.DEFAULT_RIGHT);
        MiscResources.FillIcon growthCrystal = parseFillIcon(mr, "growth_crystal");
        TextColor primaryColor = parseTextColor(mr, "primary_color", 0xFFFFFF);
        TextColor secondaryColor = parseTextColor(mr, "secondary_color", 0xFFFFFF);
        ClawInventoryData.Slot clawSlot = parseClawSlot(mr, "claw_texture_slot");

        return new MiscResources(
                Optional.empty(),
                Optional.empty(),
                altarBanner,
                castBar,
                leftArrow,
                rightArrow,
                growthCrystal,
                new MiscResources.FoodTooltip(MiscResources.FoodTooltip.DEFAULT_FOOD_TOOLTIP_FONT, "", "", Optional.empty()),
                primaryColor,
                secondaryColor,
                clawSlot,
                Optional.empty()
        );
    }

    private static MiscResources.HoverIcon parseHoverIcon(JsonObject parent, String key, MiscResources.HoverIcon fallback) {
        if (!parent.has(key) || !parent.get(key).isJsonObject()) {
            return fallback;
        }
        JsonObject obj = parent.getAsJsonObject(key);
        return new MiscResources.HoverIcon(
                getResLoc(obj, "hover_icon", fallback.hoverIcon()),
                getResLoc(obj, "icon", fallback.icon())
        );
    }

    private static MiscResources.FillIcon parseFillIcon(JsonObject parent, String key) {
        if (!parent.has(key) || !parent.get(key).isJsonObject()) {
            return new MiscResources.FillIcon(DragonSurvival.MISSING_TEXTURE, DragonSurvival.MISSING_TEXTURE);
        }
        JsonObject obj = parent.getAsJsonObject(key);
        return new MiscResources.FillIcon(
                getResLoc(obj, "empty", DragonSurvival.MISSING_TEXTURE),
                getResLoc(obj, "full", DragonSurvival.MISSING_TEXTURE)
        );
    }

    private static TextColor parseTextColor(JsonObject parent, String key, int fallbackRgb) {
        if (parent.has(key) && parent.get(key).isJsonPrimitive()) {
            return java.util.Objects.requireNonNullElse(TextColor.parseColor(parent.get(key).getAsString()), TextColor.fromRgb(fallbackRgb));
        }
        return TextColor.fromRgb(fallbackRgb);
    }

    private static ClawInventoryData.Slot parseClawSlot(JsonObject parent, String key) {
        if (!parent.has(key) || !parent.get(key).isJsonPrimitive()) {
            return ClawInventoryData.Slot.PICKAXE;
        }
        return switch (parent.get(key).getAsString().toLowerCase(Locale.ROOT)) {
            case "sword" -> ClawInventoryData.Slot.SWORD;
            case "axe" -> ClawInventoryData.Slot.AXE;
            case "shovel" -> ClawInventoryData.Slot.SHOVEL;
            default -> ClawInventoryData.Slot.PICKAXE;
        };
    }

    private static void mergeStageResources(JsonObject root) {
        if (!root.has("values") || !root.get("values").isJsonObject()) {
            return;
        }
        JsonObject values = root.getAsJsonObject("values");
        for (Map.Entry<String, JsonElement> speciesEntry : values.entrySet()) {
            String speciesKeyStr = speciesEntry.getKey();
            if (speciesKeyStr.startsWith("neoforge:") || speciesKeyStr.startsWith("forge:") || !speciesEntry.getValue().isJsonObject()) {
                continue;
            }
            ResourceLocation speciesId = ResourceLocation.tryParse(speciesKeyStr);
            if (speciesId == null) {
                continue;
            }
            JsonObject stageMapObj = speciesEntry.getValue().getAsJsonObject();
            Map<ResourceKey<DragonStage>, StageResources.StageResource> target =
                    STAGE_RESOURCES.computeIfAbsent(speciesId, k -> new LinkedHashMap<>());

            for (Map.Entry<String, JsonElement> stageEntry : stageMapObj.entrySet()) {
                String stageKeyStr = stageEntry.getKey();
                if (stageKeyStr.startsWith("neoforge:") || stageKeyStr.startsWith("forge:") || "replace".equals(stageKeyStr) || !stageEntry.getValue().isJsonObject()) {
                    continue;
                }
                ResourceLocation stageId = ResourceLocation.tryParse(stageKeyStr);
                if (stageId == null) {
                    continue;
                }
                JsonObject srObj = stageEntry.getValue().getAsJsonObject();
                ResourceLocation skin = DragonSurvival.MISSING_TEXTURE;
                ResourceLocation glow = DragonSurvival.MISSING_TEXTURE;
                if (srObj.has("default_skin") && srObj.get("default_skin").isJsonObject()) {
                    JsonObject dsObj = srObj.getAsJsonObject("default_skin");
                    skin = getResLoc(dsObj, "skin", DragonSurvival.MISSING_TEXTURE);
                    glow = getResLoc(dsObj, "glow_skin", DragonSurvival.MISSING_TEXTURE);
                }
                ResourceLocation hover = DragonSurvival.MISSING_TEXTURE;
                ResourceLocation icon = DragonSurvival.MISSING_TEXTURE;
                if (srObj.has("growth_icon") && srObj.get("growth_icon").isJsonObject()) {
                    JsonObject giObj = srObj.getAsJsonObject("growth_icon");
                    hover = getResLoc(giObj, "hover_icon", DragonSurvival.MISSING_TEXTURE);
                    icon = getResLoc(giObj, "icon", DragonSurvival.MISSING_TEXTURE);
                }
                ResourceKey<DragonStage> stageKey = ResourceKey.create(DragonStage.REGISTRY, stageId);
                target.put(stageKey, new StageResources.StageResource(
                        new StageResources.GrowthIcon(hover, icon),
                        new StageResources.DefaultSkin(skin, glow)
                ));
            }
        }
    }

    private static void mergeBodyIcons(JsonObject root) {
        if (!root.has("values") || !root.get("values").isJsonObject()) {
            return;
        }
        JsonObject values = root.getAsJsonObject("values");
        for (Map.Entry<String, JsonElement> bodyEntry : values.entrySet()) {
            String bodyKeyStr = bodyEntry.getKey();
            if (bodyKeyStr.startsWith("neoforge:") || bodyKeyStr.startsWith("forge:") || !bodyEntry.getValue().isJsonObject()) {
                continue;
            }
            ResourceLocation bodyId = ResourceLocation.tryParse(bodyKeyStr);
            if (bodyId == null) {
                continue;
            }
            JsonObject iconMapObj = bodyEntry.getValue().getAsJsonObject();
            Map<ResourceKey<DragonSpecies>, ResourceLocation> target =
                    BODY_ICONS.computeIfAbsent(bodyId, k -> new LinkedHashMap<>());

            for (Map.Entry<String, JsonElement> spEntry : iconMapObj.entrySet()) {
                String spKeyStr = spEntry.getKey();
                if (spKeyStr.startsWith("neoforge:") || spKeyStr.startsWith("forge:") || "replace".equals(spKeyStr) || !spEntry.getValue().isJsonPrimitive()) {
                    continue;
                }
                ResourceLocation speciesId = ResourceLocation.tryParse(spKeyStr);
                ResourceLocation iconLoc = ResourceLocation.tryParse(spEntry.getValue().getAsString());
                if (speciesId != null && iconLoc != null) {
                    target.put(ResourceKey.create(DragonSpecies.REGISTRY, speciesId), iconLoc);
                }
            }
        }
    }

    private static void rebuildOrderingAndBounds() {
        List<String> order = new ArrayList<>();
        for (String builtIn : BUILT_IN_SPECIES_ORDER) {
            if (SPECIES.containsKey(new ResourceLocation(builtIn))) {
                order.add(builtIn);
            }
        }
        List<String> addons = new ArrayList<>();
        for (ResourceLocation id : SPECIES.keySet()) {
            String idStr = id.toString();
            if (!BUILT_IN_SPECIES_ORDER.contains(idStr)) {
                addons.add(idStr);
            }
        }
        addons.sort(String::compareTo);
        order.addAll(addons);
        orderedSpeciesIds = List.copyOf(order);

        double min = Double.MAX_VALUE;
        double max = Double.MIN_VALUE;
        for (Holder.Reference<DragonStage> sh : STAGES.values()) {
            MiscCodecs.Bounds b = sh.value().growthRange();
            if (b.min() < min) min = b.min();
            if (b.max() > max) max = b.max();
        }
        globalGrowthBounds = (min < max) ? new MiscCodecs.Bounds(min, max) : new MiscCodecs.Bounds(10.0, 60.0);
    }

    public static List<String> getSpeciesOptions() {
        ensureLoaded();
        return orderedSpeciesIds;
    }

    public static List<String> getBodyOptionsForSpecies(String speciesId) {
        ensureLoaded();
        Holder<DragonSpecies> species = getSpecies(speciesId);
        List<String> out = new ArrayList<>();
        for (Holder<DragonBody> bh : species.value().bodies()) {
            bh.unwrapKey().ifPresent(k -> out.add(k.location().toString()));
        }
        if (out.isEmpty()) {
            for (String b : BUILT_IN_BODY_ORDER) {
                if (BODIES.containsKey(new ResourceLocation(b))) {
                    out.add(b);
                }
            }
        }
        return out;
    }

    public static List<String> getStageOptionsForSpecies(String speciesId) {
        ensureLoaded();
        Holder<DragonSpecies> species = getSpecies(speciesId);
        List<String> out = new ArrayList<>();
        species.value().stages().ifPresent(set -> {
            for (Holder<DragonStage> sh : set) {
                sh.unwrapKey().ifPresent(k -> out.add(k.location().toString()));
            }
        });
        if (out.isEmpty()) {
            out.addAll(DEFAULT_STAGE_ORDER);
        }
        return out;
    }

    public static boolean hasSpecies(ResourceLocation id) {
        ensureLoaded();
        return id != null && SPECIES.containsKey(id);
    }

    public static boolean isVisualSpeciesHolder(Holder<DragonSpecies> holder) {
        if (holder == null) {
            return false;
        }
        return holder.unwrapKey()
                .map(k -> SPECIES.get(k.location()) == holder)
                .orElse(false);
    }

    public static Holder<DragonBody> getBody(String id) {
        return getBodyRef(normalizeId(id, "center"));
    }

    public static Holder<DragonSpecies> getSpecies(String id) {
        return getSpeciesRef(normalizeId(id, "cave_dragon"));
    }

    public static Holder<DragonStage> getStage(String id) {
        return getStageRef(normalizeId(id, "adult"));
    }

    public static Holder.Reference<DragonBody> getBodyRef(ResourceLocation id) {
        ensureLoaded();
        Holder.Reference<DragonBody> holder = id != null ? BODIES.get(id) : null;
        if (holder != null) {
            return holder;
        }
        Holder.Reference<DragonBody> center = BODIES.get(DragonBodies.CENTER.location());
        return center != null ? center : BODIES.values().iterator().next();
    }

    public static Holder.Reference<DragonSpecies> getSpeciesRef(ResourceLocation id) {
        ensureLoaded();
        Holder.Reference<DragonSpecies> holder = id != null ? SPECIES.get(id) : null;
        if (holder != null) {
            return holder;
        }
        Holder.Reference<DragonSpecies> cave = SPECIES.get(BuiltInDragonSpecies.CAVE_DRAGON.location());
        return cave != null ? cave : SPECIES.values().iterator().next();
    }

    public static Holder.Reference<DragonStage> getStageRef(ResourceLocation id) {
        ensureLoaded();
        Holder.Reference<DragonStage> holder = id != null ? STAGES.get(id) : null;
        if (holder != null) {
            return holder;
        }
        Holder.Reference<DragonStage> adult = STAGES.get(DragonStages.adult.location());
        return adult != null ? adult : STAGES.values().iterator().next();
    }

    public static Optional<Holder.Reference<DragonSpecies>> findSpeciesRef(ResourceKey<?> key) {
        ensureLoaded();
        if (key == null) return Optional.empty();
        return Optional.ofNullable(SPECIES.get(key.location()));
    }

    public static Optional<Holder.Reference<DragonBody>> findBodyRef(ResourceKey<?> key) {
        ensureLoaded();
        if (key == null) return Optional.empty();
        return Optional.ofNullable(BODIES.get(key.location()));
    }

    public static Optional<Holder.Reference<DragonStage>> findStageRef(ResourceKey<?> key) {
        ensureLoaded();
        if (key == null) return Optional.empty();
        return Optional.ofNullable(STAGES.get(key.location()));
    }

    public static List<Holder.Reference<DragonSpecies>> allSpeciesRefs() {
        ensureLoaded();
        return List.copyOf(SPECIES.values());
    }

    public static List<Holder.Reference<DragonBody>> allBodyRefs() {
        ensureLoaded();
        return List.copyOf(BODIES.values());
    }

    public static List<Holder.Reference<DragonStage>> allStageRefs() {
        ensureLoaded();
        return List.copyOf(STAGES.values());
    }

    public static List<ResourceKey<DragonSpecies>> allSpeciesKeys() {
        ensureLoaded();
        return SPECIES.values().stream().map(Holder.Reference::key).toList();
    }

    public static List<ResourceKey<DragonBody>> allBodyKeys() {
        ensureLoaded();
        return BODIES.values().stream().map(Holder.Reference::key).toList();
    }

    public static List<ResourceKey<DragonStage>> allStageKeys() {
        ensureLoaded();
        return STAGES.values().stream().map(Holder.Reference::key).toList();
    }

    public static Map<ResourceKey<DragonStage>, StageResources.StageResource> getStageResourcesMap(ResourceLocation speciesId) {
        ensureLoaded();
        return speciesId != null ? STAGE_RESOURCES.get(speciesId) : null;
    }

    public static StageResources.StageResource getStageResource(ResourceLocation speciesId, ResourceLocation stageId) {
        ensureLoaded();
        if (speciesId == null || stageId == null) {
            return null;
        }
        Map<ResourceKey<DragonStage>, StageResources.StageResource> map = STAGE_RESOURCES.get(speciesId);
        if (map == null) {
            return null;
        }
        return map.get(ResourceKey.create(DragonStage.REGISTRY, stageId));
    }

    public static Map<ResourceKey<DragonSpecies>, ResourceLocation> getBodyIconsMap(ResourceLocation bodyId) {
        ensureLoaded();
        return bodyId != null ? BODY_ICONS.get(bodyId) : null;
    }

    public static MiscCodecs.Bounds getGlobalGrowthBounds() {
        ensureLoaded();
        return globalGrowthBounds;
    }

    private static ResourceLocation getResLoc(JsonObject obj, String key, ResourceLocation fallback) {
        if (obj.has(key) && obj.get(key).isJsonPrimitive()) {
            ResourceLocation parsed = ResourceLocation.tryParse(obj.get(key).getAsString());
            if (parsed != null) {
                return parsed;
            }
        }
        return fallback;
    }

    private static boolean getBoolean(JsonObject obj, String key, boolean fallback) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsBoolean() : fallback;
    }

    private static int getInt(JsonObject obj, String key, int fallback) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsInt() : fallback;
    }

    private static double getDouble(JsonObject obj, String key, double fallback) {
        return obj.has(key) && obj.get(key).isJsonPrimitive() ? obj.get(key).getAsDouble() : fallback;
    }

    private static String stripSlash(String s) {
        return s.endsWith("/") || s.endsWith("\\") ? s.substring(0, s.length() - 1) : s;
    }
}
