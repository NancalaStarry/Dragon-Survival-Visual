# Dragon Survival: Visual

**English** | [简体中文](README_zh.md)

A pure client-side addon that displays Dragon Survival appearances on servers without Dragon Survival installed.

---

## Features

- **Visual-Only**: Zero changes to hitboxes, physics, attributes, diet, or gameplay. Sends no Dragon Survival packets to non-DS servers.
- **Safe Multiplayer Behavior**: Automatically stays completely dormant on multiplayer servers that have Dragon Survival installed. In singleplayer/LAN, prompts for confirmation before switching from visual mode to a real dragon via the Dragon Altar.
- **Dragon Editor & Emotes**: Reuse Dragon Survival's native Dragon Editor slots and Dragon Emote menu (including emote hotkeys) purely on the client.
- **Multiple Skin Sources**:
  - Default species skin
  - Dragon Editor local slot
  - Dragon Survival online skin database (with GitHub / Gitee fallback & connectivity indicator)
  - Local PNG skins (`config/dragonsurvivalvisual/skins/*.png`, optional `*_glow.png`)
- **First-Person Dragon Body & Elytra Animation**: Optional first-person 3D dragon body rendering (automatically hides vanilla arms) and Elytra glide/dive animation mapping.
- **Multiplayer Player List**: Automatically detect remote players in Dragon Survival's online skin database, or manage custom per-player overrides via `config/dragonsurvivalvisual/lists/player_list.json` (with OS file picker, drag-and-drop import, and conflict resolution).
- **Third-Party Addon Support**: Dynamically scans loaded Dragon Survival addon jars for custom species, bodies, stages, emote sets, stage resources, and body icons. For addons that register mandatory network channels, an optional **`[Experimental] Bypass DS Addon Channels`** toggle is available under **`V` → Multiplayer** (disabled by default; requires restarting Minecraft).
  - *Note: Some addons include special client-side logic that relies on a server counterpart, so 100% compatibility cannot be guaranteed. If an addon behaves unexpectedly with this option enabled, please turn it off or remove that addon, and do not report the issue to the original addon author.*

## Requirements

| Minecraft | Loader | Dragon Survival | GeckoLib | Java |
| --- | --- | --- | --- | --- |
| `26.1.2` | NeoForge `26.1.2.78+` | `2.1.12-beta+` | `5.5.2+` | Java 25 |
| `1.21.1` | NeoForge `21.1.186+` | `2.0.74+` | `4.9.5+` | Java 21 |
| `1.20.1` | Forge `47.1+` | `2.0+` | `4.8.6+` | Java 17 |

> **Client-side only**: Do not install on dedicated servers. If placed on a server by mistake, it logs a warning and skips initialization.

## Controls & Config

- Press **`V`** in-game (configurable in Controls) to open **Dragon Survival: Visual** settings.
- Use **Dragon Survival's Emote Menu** keybind (or the button in `V` settings) to play dragon emotes and bind emote hotkeys.
- Config files:
  - Main settings: `config/dragonsurvivalvisual/visual_profiles.json`
  - Player override list: `config/dragonsurvivalvisual/lists/player_list.json`
  - Local PNG skins: `config/dragonsurvivalvisual/skins/`

## Disclaimer

This is an **unofficial** addon. It does **not** redistribute any Dragon Survival or third-party addon code, models, textures, or assets; all visual assets are loaded directly from the Dragon Survival (and addon) jars installed by the user.

## License

Licensed under the **Mulan Permissive Software License, Version 2 (MulanPSL-2.0)**. See [LICENSE](LICENSE).
