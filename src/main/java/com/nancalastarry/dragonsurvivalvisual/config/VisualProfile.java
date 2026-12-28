package com.nancalastarry.dragonsurvivalvisual.config;

import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonFactory;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure-client JSON-serializable visual profile configuration.
 */
public class VisualProfile {
    public boolean enabled = true;
    public boolean elytraFlightAnimation = true;
    public boolean renderInFirstPerson = true;

    public PlayerVisualProfile selfProfile = new PlayerVisualProfile();

    public boolean showOtherPlayers = true;
    public boolean autoShowOnlineSkinPlayers = true;
    public transient List<NamedPlayerProfile> playerOverrides = new ArrayList<>();

    public enum SkinSource {
        DEFAULT,
        EDITOR_SLOT,
        ONLINE,
        LOCAL_PNG;

        public SkinSource next() {
            SkinSource[] values = values();
            return values[(ordinal() + 1) % values.length];
        }
    }

    public static final String[] SPECIES_OPTIONS = {
            "cave_dragon",
            "forest_dragon",
            "sea_dragon"
    };

    public static final String[] BODY_OPTIONS = {
            "center",
            "north",
            "south",
            "east",
            "west"
    };

    public static final String[] STAGE_OPTIONS = {
            "newborn",
            "young",
            "adult"
    };

    public static class PlayerVisualProfile {
        public String species = "cave_dragon";
        public String body = "center";
        public String stage = "adult";
        public float scale = 1.0f;
        public boolean showWings = true;
        public boolean enableGlow = true;
        public SkinSource skinSource = SkinSource.DEFAULT;
        public int editorSlot = 1;
        public String localSkinFile = "";

        public PlayerVisualProfile() {
        }

        public static PlayerVisualProfile defaultOther() {
            PlayerVisualProfile p = new PlayerVisualProfile();
            p.skinSource = SkinSource.ONLINE;
            return p;
        }

        public PlayerVisualProfile copy() {
            PlayerVisualProfile copy = new PlayerVisualProfile();
            copy.species = this.species;
            copy.body = this.body;
            copy.stage = this.stage;
            copy.scale = this.scale;
            copy.showWings = this.showWings;
            copy.enableGlow = this.enableGlow;
            copy.skinSource = this.skinSource;
            copy.editorSlot = this.editorSlot;
            copy.localSkinFile = this.localSkinFile;
            return copy;
        }

        public void sanitize() {
            ResourceLocation speciesLoc = VisualDragonFactory.normalizeId(species, "cave_dragon");
            if (!VisualDragonFactory.hasSpecies(speciesLoc)) {
                species = "dragonsurvival:cave_dragon";
            } else {
                species = speciesLoc.toString();
            }

            List<String> validBodies = VisualDragonFactory.getBodyOptionsForSpecies(species);
            String normalizedBody = VisualDragonFactory.normalizeId(body, "center").toString();
            if (!validBodies.contains(normalizedBody)) {
                body = validBodies.isEmpty() ? "dragonsurvival:center" : validBodies.get(0);
            } else {
                body = normalizedBody;
            }

            List<String> validStages = VisualDragonFactory.getStageOptionsForSpecies(species);
            String normalizedStage = VisualDragonFactory.normalizeId(stage, "adult").toString();
            if (!validStages.contains(normalizedStage)) {
                String adultFallback = validStages.stream()
                        .filter(s -> s.endsWith(":adult"))
                        .findFirst()
                        .orElse(validStages.isEmpty() ? "dragonsurvival:adult" : validStages.get(0));
                stage = adultFallback;
            } else {
                stage = normalizedStage;
            }

            if (Float.isNaN(scale) || Float.isInfinite(scale)) scale = 1.0f;
            scale = Math.max(0.50f, Math.min(1.50f, scale));
            if (skinSource == null) skinSource = SkinSource.DEFAULT;
            if (editorSlot < 1) editorSlot = 1;
            if (editorSlot > 5) editorSlot = 5;
            if (localSkinFile == null) localSkinFile = "";
        }
    }

    public static class NamedPlayerProfile {
        public String playerName = "";
        public boolean enabled = true;
        public PlayerVisualProfile profile = new PlayerVisualProfile();

        public NamedPlayerProfile() {
        }

        public NamedPlayerProfile(String playerName, PlayerVisualProfile profile) {
            this.playerName = playerName;
            this.enabled = true;
            this.profile = profile != null ? profile : new PlayerVisualProfile();
        }

        public NamedPlayerProfile copy() {
            NamedPlayerProfile c = new NamedPlayerProfile();
            c.playerName = this.playerName;
            c.enabled = this.enabled;
            c.profile = this.profile != null ? this.profile.copy() : new PlayerVisualProfile();
            return c;
        }

        public void sanitize() {
            if (playerName == null) playerName = "";
            playerName = playerName.trim();
            if (profile == null) profile = new PlayerVisualProfile();
            profile.sanitize();
        }
    }

    public VisualProfile copy() {
        VisualProfile c = new VisualProfile();
        c.enabled = this.enabled;
        c.elytraFlightAnimation = this.elytraFlightAnimation;
        c.renderInFirstPerson = this.renderInFirstPerson;
        c.selfProfile = this.selfProfile != null ? this.selfProfile.copy() : new PlayerVisualProfile();
        c.showOtherPlayers = this.showOtherPlayers;
        c.autoShowOnlineSkinPlayers = this.autoShowOnlineSkinPlayers;
        c.playerOverrides = new ArrayList<>();
        if (this.playerOverrides != null) {
            for (NamedPlayerProfile np : this.playerOverrides) {
                if (np != null) {
                    c.playerOverrides.add(np.copy());
                }
            }
        }
        return c;
    }

    public void sanitize() {
        if (selfProfile == null) selfProfile = new PlayerVisualProfile();
        selfProfile.sanitize();
        if (playerOverrides == null) playerOverrides = new ArrayList<>();
        playerOverrides.removeIf(np -> np == null || np.playerName == null || np.playerName.trim().isEmpty());
        for (NamedPlayerProfile np : playerOverrides) {
            np.sanitize();
        }
    }

    public static String nextOption(List<String> options, String current) {
        if (options == null || options.isEmpty()) {
            return current;
        }
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).equals(current)) {
                return options.get((i + 1) % options.size());
            }
        }
        return options.get(0);
    }

    public static String nextOption(String[] options, String current) {
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(current)) {
                return options[(i + 1) % options.length];
            }
        }
        return options[0];
    }

    private static boolean contains(String[] options, String value) {
        if (value == null) return false;
        for (String opt : options) {
            if (opt.equals(value)) return true;
        }
        return false;
    }
}
