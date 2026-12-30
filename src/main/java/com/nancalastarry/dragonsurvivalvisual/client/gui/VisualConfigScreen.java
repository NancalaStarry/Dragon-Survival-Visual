package com.nancalastarry.dragonsurvivalvisual.client.gui;

import by.dragonsurvivalteam.dragonsurvival.client.skin_editor_system.CustomizationFileHandler;
import com.nancalastarry.dragonsurvivalvisual.client.DragonAddonRegistry;
import com.nancalastarry.dragonsurvivalvisual.client.LocalSkinManager;
import com.nancalastarry.dragonsurvivalvisual.client.OnlineSkinRegistry;
import com.nancalastarry.dragonsurvivalvisual.client.VisualDragonFactory;
import com.nancalastarry.dragonsurvivalvisual.client.VisualRenderContext;
import com.nancalastarry.dragonsurvivalvisual.config.BridgeConfig;
import com.nancalastarry.dragonsurvivalvisual.config.VisualConfigManager;
import com.nancalastarry.dragonsurvivalvisual.config.VisualProfile;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Three-tab scrollable configuration screen with ESC auto-save:
 * Tab 0: Appearance & Skin
 * Tab 1: Camera & Animations
 * Tab 2: Multiplayer & Player List (with clipboard JSON import/export)
 */
public class VisualConfigScreen extends Screen {
    private static final int ROW_WIDTH = 320;
    private static final int COL_W = 156;
    private static final int GAP = 8;
    private static final int RIGHT_X = COL_W + GAP;
    private static final int TAB_W = 104;
    private static final int TAB_GAP = 4;
    private static final int ITEM_HEIGHT = 24;
    private static final int LIST_TOP = 58;
    private static final AtomicBoolean FILE_DIALOG_OPEN = new AtomicBoolean(false);

    private final Screen parent;
    private final VisualProfile draft;
    private int activeTab = 0;
    private int onlinePickIndex = 0;
    private double savedScrollAmount = 0.0;
    private Component feedbackText = null;
    private int feedbackColor = 0x55FF55;

    private ConfigList configList;
    private EditBox addPlayerNameBox;

    public VisualConfigScreen(Screen parent) {
        super(Component.translatable("gui.dragonsurvivalvisual.title"));
        this.parent = parent;
        this.draft = VisualConfigManager.get().copy();
    }

    @Override
    protected void init() {
        OnlineSkinRegistry.syncSnapshotFromDragonSkins();
        double previousScroll = this.configList != null ? this.configList.getScrollAmount() : this.savedScrollAmount;
        this.clearWidgets();

        int centerX = this.width / 2;
        int tabStartX = centerX - (TAB_W * 3 + TAB_GAP * 2) / 2;

        // Top 3 category tabs (below title + status banner)
        Button tabAppearance = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.tab.appearance"),
                btn -> switchTab(0)
        ).bounds(tabStartX, 34, TAB_W, 20).build();
        tabAppearance.active = (activeTab != 0);
        addRenderableWidget(tabAppearance);

        Button tabCamera = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.tab.camera"),
                btn -> switchTab(1)
        ).bounds(tabStartX + TAB_W + TAB_GAP, 34, TAB_W, 20).build();
        tabCamera.active = (activeTab != 1);
        addRenderableWidget(tabCamera);

        Button tabMulti = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.tab.multiplayer"),
                btn -> switchTab(2)
        ).bounds(tabStartX + (TAB_W + TAB_GAP) * 2, 34, TAB_W, 20).build();
        tabMulti.active = (activeTab != 2);
        addRenderableWidget(tabMulti);

        // Scrollable content area
        int listBottom = this.height - 32;
        this.configList = new ConfigList(this.minecraft, this.width, this.height, LIST_TOP, listBottom, ITEM_HEIGHT);

        switch (activeTab) {
            case 0 -> buildAppearanceRows();
            case 1 -> buildCameraRows();
            default -> buildMultiplayerRows();
        }

        this.configList.setScrollAmount(previousScroll);
        this.savedScrollAmount = this.configList.getScrollAmount();
        addRenderableWidget(this.configList);

        // Bottom Done button (ESC also auto-saves)
        int bottomY = this.height - 26;
        addRenderableWidget(Button.builder(
                CommonComponents.GUI_DONE,
                btn -> onClose()
        ).bounds(centerX - 100, bottomY, 200, 20).build());
    }

    private void switchTab(int tab) {
        this.activeTab = tab;
        this.savedScrollAmount = 0.0;
        this.feedbackText = null;
        rebuildWidgets();
    }

    private void rebuildKeepingScroll() {
        if (this.configList != null) {
            this.savedScrollAmount = this.configList.getScrollAmount();
        }
        rebuildWidgets();
    }

    private void buildAppearanceRows() {
        VisualProfile.PlayerVisualProfile self = draft.selfProfile;

        // Row 1: Enable visual dragon (full width)
        Button enabledBtn = Button.builder(
                PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.enabled", draft.enabled),
                btn -> {
                    draft.enabled = !draft.enabled;
                    btn.setMessage(PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.enabled", draft.enabled));
                }
        ).bounds(0, 0, ROW_WIDTH, 20).build();
        this.configList.addRow(WidgetRow.full(enabledBtn));

        // Row 2: Species & Body
        Button speciesBtn = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.species", PlayerOverrideEditScreen.labelSpecies(self.species)),
                btn -> {
                    self.species = VisualProfile.nextOption(VisualDragonFactory.getSpeciesOptions(), self.species);
                    self.sanitize();
                    rebuildKeepingScroll();
                }
        ).bounds(0, 0, COL_W, 20).build();

        Button bodyBtn = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.body", PlayerOverrideEditScreen.labelBody(self.body)),
                btn -> {
                    self.body = VisualProfile.nextOption(VisualDragonFactory.getBodyOptionsForSpecies(self.species), self.body);
                    if (self.skinSource == VisualProfile.SkinSource.EDITOR_SLOT) {
                        rebuildKeepingScroll();
                    } else {
                        btn.setMessage(Component.translatable("gui.dragonsurvivalvisual.body", PlayerOverrideEditScreen.labelBody(self.body)));
                    }
                }
        ).bounds(0, 0, COL_W, 20).build();
        this.configList.addRow(WidgetRow.pair(speciesBtn, bodyBtn));

        // Row 3: Stage & Scale
        Button stageBtn = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.stage", PlayerOverrideEditScreen.labelStage(self.stage)),
                btn -> {
                    self.stage = VisualProfile.nextOption(VisualDragonFactory.getStageOptionsForSpecies(self.species), self.stage);
                    btn.setMessage(Component.translatable("gui.dragonsurvivalvisual.stage", PlayerOverrideEditScreen.labelStage(self.stage)));
                }
        ).bounds(0, 0, COL_W, 20).build();

        PlayerOverrideEditScreen.ScaleSlider scaleSlider = new PlayerOverrideEditScreen.ScaleSlider(
                0, 0, COL_W, 20, self.scale, val -> self.scale = val);
        this.configList.addRow(WidgetRow.pair(stageBtn, scaleSlider));

        // Row 4: Wings & Glow
        Button wingsBtn = Button.builder(
                PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.wings", self.showWings),
                btn -> {
                    self.showWings = !self.showWings;
                    btn.setMessage(PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.wings", self.showWings));
                }
        ).bounds(0, 0, COL_W, 20).build();

        Button glowBtn = Button.builder(
                PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.glow", self.enableGlow),
                btn -> {
                    self.enableGlow = !self.enableGlow;
                    btn.setMessage(PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.glow", self.enableGlow));
                }
        ).bounds(0, 0, COL_W, 20).build();
        this.configList.addRow(WidgetRow.pair(wingsBtn, glowBtn));

        // Row 5: Open Dragon Editor & Open Dragon Emotes
        boolean inWorld = this.minecraft != null && this.minecraft.player != null && this.minecraft.level != null;
        Button editorBtn = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.open_dragon_editor"),
                btn -> VisualDragonEditorScreen.open(this, draft)
        ).bounds(0, 0, COL_W, 20).build();
        editorBtn.active = inWorld;
        if (!inWorld) {
            editorBtn.setTooltip(Tooltip.create(Component.translatable("gui.dragonsurvivalvisual.editor_in_world_only")));
        }

        Button emoteBtn = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.open_dragon_emotes"),
                btn -> {
                    VisualConfigManager.applyAndSave(draft);
                    VisualDragonEmoteScreen.open(this);
                }
        ).bounds(0, 0, COL_W, 20).build();
        emoteBtn.active = inWorld && draft.enabled;
        if (!emoteBtn.active) {
            emoteBtn.setTooltip(Tooltip.create(Component.translatable("gui.dragonsurvivalvisual.emotes_in_world_only")));
        }
        this.configList.addRow(WidgetRow.pair(editorBtn, emoteBtn));

        // Row 6: Skin source
        Button skinSourceBtn = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.skin_source", PlayerOverrideEditScreen.labelSkinSource(self.skinSource)),
                btn -> {
                    self.skinSource = self.skinSource.next();
                    rebuildKeepingScroll();
                }
        ).bounds(0, 0, ROW_WIDTH, 20).build();
        this.configList.addRow(WidgetRow.full(skinSourceBtn));

        // Row 7+: Source-specific controls
        if (self.skinSource == VisualProfile.SkinSource.EDITOR_SLOT) {
            Button slotBtn = Button.builder(
                    PlayerOverrideEditScreen.labelEditorSlot(self.editorSlot, self),
                    btn -> {
                        self.editorSlot = (self.editorSlot % CustomizationFileHandler.MAX_SAVE_SLOTS) + 1;
                        btn.setMessage(PlayerOverrideEditScreen.labelEditorSlot(self.editorSlot, self));
                    }
            ).bounds(0, 0, ROW_WIDTH, 20).build();
            this.configList.addRow(WidgetRow.full(slotBtn));
        } else if (self.skinSource == VisualProfile.SkinSource.ONLINE) {
            Button refreshBtn = Button.builder(
                    Component.translatable("gui.dragonsurvivalvisual.refresh_online"),
                    btn -> OnlineSkinRegistry.triggerAsyncRefresh(true)
            ).bounds(0, 0, ROW_WIDTH, 20).build();
            this.configList.addRow(WidgetRow.full(refreshBtn));
            this.configList.addRow(new OnlineStatusRow());
        } else if (self.skinSource == VisualProfile.SkinSource.LOCAL_PNG) {
            String currentLabel = (self.localSkinFile == null || self.localSkinFile.isBlank())
                    ? Component.translatable("gui.dragonsurvivalvisual.local_skin_none").getString()
                    : self.localSkinFile;

            Button pngBtn = Button.builder(
                    Component.translatable("gui.dragonsurvivalvisual.local_skin_file", currentLabel),
                    btn -> {
                        List<String> avail = LocalSkinManager.getAvailableSkins();
                        if (avail.isEmpty()) {
                            self.localSkinFile = "";
                        } else {
                            int idx = avail.indexOf(self.localSkinFile);
                            self.localSkinFile = avail.get((idx + 1) % avail.size());
                        }
                        String next = self.localSkinFile.isBlank()
                                ? Component.translatable("gui.dragonsurvivalvisual.local_skin_none").getString()
                                : self.localSkinFile;
                        btn.setMessage(Component.translatable("gui.dragonsurvivalvisual.local_skin_file", next));
                    }
            ).bounds(0, 0, ROW_WIDTH, 20).build();
            this.configList.addRow(WidgetRow.full(pngBtn));

            Button rescanBtn = Button.builder(
                    Component.translatable("gui.dragonsurvivalvisual.rescan_skins"),
                    btn -> {
                        LocalSkinManager.clearCache();
                        rebuildKeepingScroll();
                    }
            ).bounds(0, 0, COL_W, 20).build();

            Button openFolderBtn = Button.builder(
                    Component.translatable("gui.dragonsurvivalvisual.open_skins_folder"),
                    btn -> Util.getPlatform().openFile(LocalSkinManager.getSkinsDir().toFile())
            ).bounds(0, 0, COL_W, 20).build();
            this.configList.addRow(WidgetRow.pair(rescanBtn, openFolderBtn));

            if (LocalSkinManager.getAvailableSkins().isEmpty()) {
                this.configList.addRow(new HintRow(Component.translatable("gui.dragonsurvivalvisual.local_skin_empty_hint")));
            }
        }
    }

    private void buildCameraRows() {
        // Row 1: First-person dragon body (also hides vanilla Steve arm)
        Button firstPersonBtn = Button.builder(
                PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.first_person", draft.renderInFirstPerson),
                btn -> {
                    draft.renderInFirstPerson = !draft.renderInFirstPerson;
                    btn.setMessage(PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.first_person", draft.renderInFirstPerson));
                }
        ).bounds(0, 0, ROW_WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.dragonsurvivalvisual.first_person.tooltip")))
                .build();
        this.configList.addRow(WidgetRow.full(firstPersonBtn));

        // Row 2: Elytra flight anim
        Button elytraBtn = Button.builder(
                PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.elytra_flight", draft.elytraFlightAnimation),
                btn -> {
                    draft.elytraFlightAnimation = !draft.elytraFlightAnimation;
                    btn.setMessage(PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.elytra_flight", draft.elytraFlightAnimation));
                }
        ).bounds(0, 0, ROW_WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.dragonsurvivalvisual.elytra_flight.tooltip")))
                .build();
        this.configList.addRow(WidgetRow.full(elytraBtn));
    }

    private void buildMultiplayerRows() {
        // Row 1: Show other players & Auto-show online skin DB players
        Button showOthersBtn = Button.builder(
                PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.show_other_players", draft.showOtherPlayers),
                btn -> {
                    draft.showOtherPlayers = !draft.showOtherPlayers;
                    btn.setMessage(PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.show_other_players",
                            draft.showOtherPlayers));
                }
        ).bounds(0, 0, COL_W, 20).build();

        Button autoShowOnlineBtn = Button.builder(
                PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.auto_show_online_players", draft.autoShowOnlineSkinPlayers),
                btn -> {
                    draft.autoShowOnlineSkinPlayers = !draft.autoShowOnlineSkinPlayers;
                    btn.setMessage(PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.auto_show_online_players",
                            draft.autoShowOnlineSkinPlayers));
                }
        ).bounds(0, 0, COL_W, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.dragonsurvivalvisual.auto_show_online_players.tooltip")))
                .build();
        this.configList.addRow(WidgetRow.pair(showOthersBtn, autoShowOnlineBtn));

        // Row 2: Refresh online skin DB (async, never blocks render thread)
        Button refreshDbBtn = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.refresh_online"),
                btn -> OnlineSkinRegistry.triggerAsyncRefresh(true)
        ).bounds(0, 0, ROW_WIDTH, 20).build();
        this.configList.addRow(WidgetRow.full(refreshDbBtn));

        // Row 3: Live GitHub / Gitee connectivity indicator
        this.configList.addRow(new OnlineStatusRow());

        // Opt-in experimental third-party addon channel bypass (requires restart)
        boolean addonBypassEnabled = DragonAddonRegistry.isExperimentalAddonBypassEnabled();
        Button addonBypassBtn = Button.builder(
                PlayerOverrideEditScreen.boolLabel("gui.dragonsurvivalvisual.experimental_addon_channels", addonBypassEnabled),
                btn -> {
                    boolean next = !DragonAddonRegistry.isExperimentalAddonBypassEnabled();
                    BridgeConfig.EXPERIMENTAL_BYPASS_ADDON_CHANNELS.set(next);
                    BridgeConfig.EXPERIMENTAL_BYPASS_ADDON_CHANNELS.save();
                    rebuildKeepingScroll();
                }
        ).bounds(0, 0, ROW_WIDTH, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.dragonsurvivalvisual.experimental_addon_channels.tooltip")))
                .build();
        this.configList.addRow(WidgetRow.full(addonBypassBtn));

        if (addonBypassEnabled != DragonAddonRegistry.wasBypassEnabledAtStartup()) {
            this.configList.addRow(new ColoredTextRow(
                    Component.translatable("gui.dragonsurvivalvisual.experimental_addon_channels.restart"),
                    0xFFFF55
            ));
        }

        // Row 4: Open list folder (points directly to player_list.json) & Import list file
        Button openListFolderBtn = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.open_list_folder"),
                btn -> {
                    VisualConfigManager.applyAndSave(draft);
                    Util.getPlatform().openFile(VisualConfigManager.getListsDir().toFile());
                }
        ).bounds(0, 0, COL_W, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.dragonsurvivalvisual.open_list_folder.tooltip")))
                .build();

        Button importBtn = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.import_overrides"),
                btn -> openImportFileDialog()
        ).bounds(0, 0, COL_W, 20)
                .tooltip(Tooltip.create(Component.translatable("gui.dragonsurvivalvisual.import_overrides.tooltip")))
                .build();
        this.configList.addRow(WidgetRow.pair(openListFolderBtn, importBtn));

        if (this.feedbackText != null) {
            this.configList.addRow(new ColoredTextRow(this.feedbackText, this.feedbackColor));
        }

        // Add player name + Add button + Pick online player button
        int nameBoxW = 148;
        int addBtnW = 58;
        int pickBtnW = ROW_WIDTH - nameBoxW - addBtnW - 8;

        this.addPlayerNameBox = new EditBox(this.font, 0, 0, nameBoxW, 20,
                Component.translatable("gui.dragonsurvivalvisual.player_name"));
        this.addPlayerNameBox.setMaxLength(32);
        this.addPlayerNameBox.setHint(Component.translatable("gui.dragonsurvivalvisual.player_name_hint"));

        Button addBtn = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.add_player"),
                btn -> {
                    String name = addPlayerNameBox.getValue().trim();
                    if (!name.isEmpty()) {
                        addOrFocusOverride(name);
                        addPlayerNameBox.setValue("");
                        rebuildKeepingScroll();
                    }
                }
        ).bounds(0, 0, addBtnW, 20).build();

        List<String> onlineNames = getOnlineRemotePlayerNames();
        Button pickBtn = Button.builder(
                Component.translatable("gui.dragonsurvivalvisual.pick_online"),
                btn -> {
                    List<String> names = getOnlineRemotePlayerNames();
                    if (!names.isEmpty()) {
                        String picked = names.get(onlinePickIndex % names.size());
                        onlinePickIndex++;
                        addPlayerNameBox.setValue(picked);
                    }
                }
        ).bounds(0, 0, pickBtnW, 20).build();
        pickBtn.active = !onlineNames.isEmpty();

        this.configList.addRow(new WidgetRow(List.of(
                new PositionedWidget(this.addPlayerNameBox, 0),
                new PositionedWidget(addBtn, nameBoxW + 4),
                new PositionedWidget(pickBtn, nameBoxW + addBtnW + 8)
        )));

        // Per-player override rows (scrolls naturally)
        if (draft.playerOverrides.isEmpty()) {
            this.configList.addRow(new HintRow(Component.translatable("gui.dragonsurvivalvisual.no_overrides")));
        } else {
            for (int i = 0; i < draft.playerOverrides.size(); i++) {
                this.configList.addRow(new OverrideRow(i));
            }
        }
    }

    private void openImportFileDialog() {
        if (!FILE_DIALOG_OPEN.compareAndSet(false, true)) {
            return;
        }
        Minecraft mc = this.minecraft;
        String defaultDir = VisualConfigManager.getListsDir().toAbsolutePath().toString() + File.separator;
        String title = Component.translatable("gui.dragonsurvivalvisual.import_overrides").getString();

        CompletableFuture.runAsync(() -> {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer filters = stack.mallocPointer(1);
                filters.put(stack.UTF8("*.json"));
                filters.flip();

                String selected = TinyFileDialogs.tinyfd_openFileDialog(title, defaultDir, filters, "JSON Files (*.json)", false);
                if (selected == null || selected.isBlank()) {
                    return;
                }
                Path path = Path.of(selected);
                Optional<List<VisualProfile.NamedPlayerProfile>> imported = VisualConfigManager.importOverridesFromFile(path);
                if (mc != null) {
                    mc.execute(() -> applyImportedOverrides(path, imported, false));
                }
            } finally {
                FILE_DIALOG_OPEN.set(false);
            }
        });
    }

    private void applyImportedOverrides(Path path, Optional<List<VisualProfile.NamedPlayerProfile>> imported, boolean switchToMultiTab) {
        if (this.minecraft != null && this.minecraft.screen != this) {
            return;
        }
        if (switchToMultiTab && this.activeTab != 2) {
            this.activeTab = 2;
            this.savedScrollAmount = 0.0;
        }
        if (imported.isEmpty()) {
            this.feedbackText = Component.translatable("gui.dragonsurvivalvisual.import_failed");
            this.feedbackColor = 0xFF5555;
            rebuildKeepingScroll();
            return;
        }

        List<VisualProfile.NamedPlayerProfile> entries = imported.get();
        String fileName = path.getFileName() != null ? path.getFileName().toString() : path.toString();

        Set<String> existingNames = new HashSet<>();
        for (VisualProfile.NamedPlayerProfile existing : draft.playerOverrides) {
            existingNames.add(existing.playerName.toLowerCase(Locale.ROOT));
        }

        List<String> conflictNames = new ArrayList<>();
        List<VisualProfile.NamedPlayerProfile> newEntries = new ArrayList<>();
        for (VisualProfile.NamedPlayerProfile np : entries) {
            if (existingNames.contains(np.playerName.toLowerCase(Locale.ROOT))) {
                conflictNames.add(np.playerName);
            } else {
                newEntries.add(np);
            }
        }

        if (conflictNames.isEmpty()) {
            for (VisualProfile.NamedPlayerProfile np : newEntries) {
                upsertOverride(np);
            }
            this.feedbackText = Component.translatable("gui.dragonsurvivalvisual.import_success",
                    newEntries.size(), fileName);
            this.feedbackColor = 0x55FF55;
            rebuildKeepingScroll();
            return;
        }

        this.minecraft.setScreen(new OverrideImportConflictScreen(
                this,
                fileName,
                conflictNames,
                newEntries.size(),
                resolution -> {
                    switch (resolution) {
                        case OVERWRITE -> {
                            for (VisualProfile.NamedPlayerProfile np : entries) {
                                upsertOverride(np);
                            }
                            this.feedbackText = Component.translatable("gui.dragonsurvivalvisual.import_success_overwrite",
                                    conflictNames.size(), newEntries.size(), fileName);
                            this.feedbackColor = 0x55FF55;
                        }
                        case SKIP -> {
                            for (VisualProfile.NamedPlayerProfile np : newEntries) {
                                upsertOverride(np);
                            }
                            this.feedbackText = Component.translatable("gui.dragonsurvivalvisual.import_success_skip",
                                    newEntries.size(), conflictNames.size(), fileName);
                            this.feedbackColor = 0x55FF55;
                        }
                        case CANCEL -> {
                            this.feedbackText = Component.translatable("gui.dragonsurvivalvisual.import_cancelled");
                            this.feedbackColor = 0xAAAAAA;
                        }
                    }
                    rebuildKeepingScroll();
                }
        ));
    }

    @Override
    public void onFilesDrop(List<Path> paths) {
        if (paths == null || paths.isEmpty()) {
            return;
        }
        for (Path path : paths) {
            if (path == null || path.getFileName() == null) {
                continue;
            }
            String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
            if (name.endsWith(".json")) {
                Optional<List<VisualProfile.NamedPlayerProfile>> imported = VisualConfigManager.importOverridesFromFile(path);
                applyImportedOverrides(path, imported, true);
                return;
            }
        }
    }

    private void upsertOverride(VisualProfile.NamedPlayerProfile incoming) {
        for (int i = 0; i < draft.playerOverrides.size(); i++) {
            if (draft.playerOverrides.get(i).playerName.equalsIgnoreCase(incoming.playerName)) {
                draft.playerOverrides.set(i, incoming.copy());
                return;
            }
        }
        draft.playerOverrides.add(incoming.copy());
    }

    private void addOrFocusOverride(String name) {
        for (VisualProfile.NamedPlayerProfile entry : draft.playerOverrides) {
            if (entry.playerName.equalsIgnoreCase(name)) {
                return;
            }
        }
        VisualProfile.PlayerVisualProfile p = VisualProfile.PlayerVisualProfile.defaultOther();
        draft.playerOverrides.add(new VisualProfile.NamedPlayerProfile(name, p));
    }

    private List<String> getOnlineRemotePlayerNames() {
        List<String> names = new ArrayList<>();
        if (this.minecraft == null || this.minecraft.getConnection() == null) {
            return names;
        }
        String selfName = this.minecraft.player != null ? this.minecraft.player.getGameProfile().getName() : "";
        Collection<PlayerInfo> infos = this.minecraft.getConnection().getOnlinePlayers();
        for (PlayerInfo info : infos) {
            String n = info.getProfile() != null ? info.getProfile().getName() : "";
            if (!n.isEmpty() && !n.equalsIgnoreCase(selfName)) {
                names.add(n);
            }
        }
        return names;
    }

    private StatusInfo resolveStatusInfo() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return new StatusInfo(Component.translatable("gui.dragonsurvivalvisual.status.menu"), 0xAAAAAA);
        }
        if (!VisualRenderContext.serverSupportsDragonSurvival()) {
            return new StatusInfo(Component.translatable("gui.dragonsurvivalvisual.status.vanilla"), 0x55FF55);
        }
        if (VisualRenderContext.isSingleplayerOrLan()) {
            if (this.minecraft.player != null && VisualRenderContext.isRealDragon(this.minecraft.player)) {
                return new StatusInfo(Component.translatable("gui.dragonsurvivalvisual.status.local_real_dragon"), 0xFFAA00);
            }
            return new StatusInfo(Component.translatable("gui.dragonsurvivalvisual.status.local"), 0x55FFFF);
        }
        return new StatusInfo(Component.translatable("gui.dragonsurvivalvisual.status.ds_server"), 0xFFAA00);
    }

    private record StatusInfo(Component text, int color) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        int centerX = this.width / 2;
        graphics.drawCenteredString(this.font, this.title, centerX, 8, 0xFFFFFF);
        StatusInfo status = resolveStatusInfo();
        graphics.drawCenteredString(this.font, status.text, centerX, 20, status.color);
    }

    @Override
    public void onClose() {
        VisualConfigManager.applyAndSave(draft);
        this.minecraft.setScreen(parent);
    }

    private record PositionedWidget(AbstractWidget widget, int relX) {
    }

    private abstract static class ConfigRow extends ContainerObjectSelectionList.Entry<ConfigRow> {
    }

    private static class WidgetRow extends ConfigRow {
        private final List<PositionedWidget> items;
        private final List<AbstractWidget> widgets;

        WidgetRow(List<PositionedWidget> items) {
            this.items = items;
            this.widgets = items.stream().map(PositionedWidget::widget).toList();
        }

        static WidgetRow full(AbstractWidget widget) {
            return new WidgetRow(List.of(new PositionedWidget(widget, 0)));
        }

        static WidgetRow pair(AbstractWidget left, AbstractWidget right) {
            return new WidgetRow(List.of(
                    new PositionedWidget(left, 0),
                    new PositionedWidget(right, RIGHT_X)
            ));
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovering, float partialTick) {
            for (PositionedWidget item : items) {
                item.widget.setX(left + item.relX);
                item.widget.setY(top + 2);
                item.widget.render(graphics, mouseX, mouseY, partialTick);
            }
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return widgets;
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return widgets;
        }
    }

    private class ColoredTextRow extends ConfigRow {
        private final Component text;
        private final int color;

        ColoredTextRow(Component text, int color) {
            this.text = text;
            this.color = color;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovering, float partialTick) {
            graphics.drawCenteredString(VisualConfigScreen.this.font, text, left + width / 2, top + 6, color);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of();
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of();
        }
    }

    private class HintRow extends ColoredTextRow {
        HintRow(Component text) {
            super(text, 0xAAAAAA);
        }
    }

    private class OnlineStatusRow extends ConfigRow {
        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovering, float partialTick) {
            OnlineSkinRegistry.Status st = OnlineSkinRegistry.getStatus();
            Component text;
            int color;
            switch (st) {
                case CHECKING -> {
                    text = Component.translatable("gui.dragonsurvivalvisual.online_status.checking");
                    color = 0xFFFF55;
                }
                case CONNECTED_GITHUB -> {
                    text = Component.translatable("gui.dragonsurvivalvisual.online_status.github");
                    color = 0x55FF55;
                }
                case CONNECTED_GITEE -> {
                    text = Component.translatable("gui.dragonsurvivalvisual.online_status.gitee");
                    color = 0x55FFFF;
                }
                case UNREACHABLE -> {
                    text = Component.translatable("gui.dragonsurvivalvisual.online_status.unreachable");
                    color = 0xFF5555;
                }
                default -> {
                    text = Component.translatable("gui.dragonsurvivalvisual.online_status.unknown");
                    color = 0xAAAAAA;
                }
            }
            graphics.drawCenteredString(VisualConfigScreen.this.font, text, left + width / 2, top + 6, color);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of();
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of();
        }
    }

    private class OverrideRow extends ConfigRow {
        private static final int TOGGLE_W = 54;
        private static final int EDIT_W = 48;
        private static final int DEL_W = 44;

        private final int index;
        private final VisualProfile.NamedPlayerProfile entry;
        private final Button toggleBtn;
        private final Button editBtn;
        private final Button delBtn;
        private final List<AbstractWidget> widgets;

        OverrideRow(int index) {
            this.index = index;
            this.entry = draft.playerOverrides.get(index);

            this.toggleBtn = Button.builder(
                    Component.translatable(entry.enabled ? "gui.dragonsurvivalvisual.on" : "gui.dragonsurvivalvisual.off"),
                    btn -> {
                        entry.enabled = !entry.enabled;
                        btn.setMessage(Component.translatable(entry.enabled
                                ? "gui.dragonsurvivalvisual.on"
                                : "gui.dragonsurvivalvisual.off"));
                    }
            ).bounds(0, 0, TOGGLE_W, 18).build();

            this.editBtn = Button.builder(
                    Component.translatable("gui.dragonsurvivalvisual.edit"),
                    btn -> VisualConfigScreen.this.minecraft.setScreen(
                            new PlayerOverrideEditScreen(VisualConfigScreen.this, entry, VisualConfigScreen.this::rebuildKeepingScroll))
            ).bounds(0, 0, EDIT_W, 18).build();

            this.delBtn = Button.builder(
                    Component.translatable("gui.dragonsurvivalvisual.delete"),
                    btn -> {
                        if (this.index >= 0 && this.index < draft.playerOverrides.size()) {
                            draft.playerOverrides.remove(this.index);
                            rebuildKeepingScroll();
                        }
                    }
            ).bounds(0, 0, DEL_W, 18).build();

            this.widgets = List.of(toggleBtn, editBtn, delBtn);
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovering, float partialTick) {
            String speciesName = PlayerOverrideEditScreen.labelSpecies(entry.profile.species).getString();
            String summary = entry.playerName + " (" + speciesName + ")";
            int btnStartX = left + width - TOGGLE_W - EDIT_W - DEL_W - 8;
            graphics.drawString(VisualConfigScreen.this.font, summary, left + 2, top + 6,
                    entry.enabled ? 0xFFFFFF : 0x888888);

            toggleBtn.setX(btnStartX);
            toggleBtn.setY(top + 2);
            toggleBtn.render(graphics, mouseX, mouseY, partialTick);

            editBtn.setX(btnStartX + TOGGLE_W + 4);
            editBtn.setY(top + 2);
            editBtn.render(graphics, mouseX, mouseY, partialTick);

            delBtn.setX(btnStartX + TOGGLE_W + EDIT_W + 8);
            delBtn.setY(top + 2);
            delBtn.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return widgets;
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return widgets;
        }
    }

    private static class ConfigList extends ContainerObjectSelectionList<ConfigRow> {
        ConfigList(Minecraft mc, int width, int height, int top, int bottom, int itemHeight) {
            super(mc, width, height, top, bottom, itemHeight);
        }

        void addRow(ConfigRow row) {
            this.addEntry(row);
        }

        @Override
        public int getRowWidth() {
            return ROW_WIDTH;
        }

        @Override
        protected int getScrollbarPosition() {
            return this.width / 2 + ROW_WIDTH / 2 + 8;
        }
    }
}
