# Dragon Survival: Visual | 龙之生存：来客化身

A pure client-side addon that displays Dragon Survival appearances on servers without Dragon Survival installed.

一款纯客户端视觉附属模组，用于在未安装《龙之生存（Dragon Survival）》的服务器上显示龙之生存外观。

---

## Features | 主要特性

- **Pure Visual Only / 纯视觉表现**: Zero changes to hitboxes, physics, attributes, diet, or gameplay. Sends no Dragon Survival packets to non-DS servers.
- **Safe Multiplayer Behavior / 安全休眠机制**: Automatically stays completely dormant on multiplayer servers that have Dragon Survival installed. In singleplayer/LAN, prompts for confirmation before switching from visual mode to a real dragon via the Dragon Altar.
- **Dragon Editor & Emotes / 妆饰龙形与动作表情**: Reuse Dragon Survival's native Dragon Editor slots and Dragon Emote menu (including emote hotkeys) purely on the client.
- **Multiple Skin Sources / 多种皮肤来源**:
  - Default species skin（默认物种皮肤）
  - Dragon Editor local slot（妆饰龙形槽位）
  - Dragon Survival online skin database with GitHub / Gitee fallback & connectivity indicator（在线皮肤库，支持 GitHub / Gitee 连通性检测）
  - Local PNG skins (`config/dragonsurvivalvisual/skins/*.png`, optional `*_glow.png`)（本地 PNG 皮肤）
- **First-Person Dragon Body & Elytra Anim / 第一人称龙身与鞘翅动画**: Optional first-person 3D dragon body rendering (automatically hides vanilla arms) and Elytra glide/dive animation mapping.
- **Multiplayer Player List / 多人名单与自动识别**: Automatically detect remote players in Dragon Survival's online skin database, or manage custom per-player overrides via `config/dragonsurvivalvisual/lists/player_list.json` (with OS file picker, drag-and-drop import, and conflict resolution).
- **Third-Party Addon Support / 第三方龙生附属兼容**: Dynamically scans loaded addon jars for custom species, bodies, stages, emote sets, stage resources, and body icons.

## Requirements | 运行依赖

| Minecraft | Loader | Dragon Survival | GeckoLib | Java |
| --- | --- | --- | --- | --- |
| `1.21.1` | NeoForge `21.1.186+` | `2.0.74+` | `4.9.5+` | Java 21 |
| `1.20.1` | Forge `47.1+` | `2.0+` | `4.8.6+` | Java 17 |

> **Client-side only**: Do not install on dedicated servers. If placed on a server by mistake, it logs a warning and skips initialization.
> **仅限客户端**：请勿安装在服务端。

## Controls & Config | 按键与配置

- Press **`V`** in-game (configurable in Controls) to open **Dragon Survival: Visual** settings.
- Use **Dragon Survival's Emote Menu** keybind (or the button in `V` settings) to play dragon emotes and bind emote hotkeys.
- Config files:
  - Main settings: `config/dragonsurvivalvisual/visual_profiles.json`
  - Player override list: `config/dragonsurvivalvisual/lists/player_list.json`
  - Local PNG skins: `config/dragonsurvivalvisual/skins/`

## Disclaimer | 声明

This is an **unofficial** addon. It does **not** redistribute any Dragon Survival or third-party addon code, models, textures, or assets; all visual assets are loaded directly from the Dragon Survival (and addon) jars installed by the user.

本模组为**非官方**客户端附属，**不包含也不分发**任何《龙之生存》或第三方附属的代码、模型与贴图资源。

## License | 开源协议

Licensed under the **Mulan Permissive Software License, Version 2 (MulanPSL-2.0)**. See [LICENSE](LICENSE).
