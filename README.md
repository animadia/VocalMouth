<p align="center">
  <img src="src/main/resources/assets/vocalmouth/icon.png" alt="VocalMouth mod icon" width="144">
</p>

<p align="center">
  <strong>A Minecraft Java mod that gives your character a mouth that moves when you chat or talk.</strong>
  <br>
  Made for expressive multiplayer moments.
</p>

<p align="center">
  <a href="https://animadia.github.io/VocalMouth/"><strong>✦ Open the project website</strong></a>
  &nbsp; · &nbsp;
  <a href="https://github.com/animadia/VocalMouth/releases/latest">Download latest release</a>
  &nbsp; · &nbsp;
  <a href="../../issues">Report a problem</a>
</p>

---

## The idea

Your character should look like they're actually speaking. VocalMouth animates custom mouth shapes from in-game chat and voice, so friends can see who is talking.

## Features

| Feature | What it does |
| --- | --- |
| **Chat lip sync** | Changes mouth shapes based on syllables, tuned for Indonesian, including é / ê / "eu", numbers and common abbreviations. |
| **Voice lip sync** | Works with [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat), using vowel shapes: a, i, u, e, o. |
| **Two mouth styles** | Choose a pixel mouth or a 3D furry muzzle. |
| **In-game editor** | Customize colors, use the skin eyedropper, and configure special words. |
| **Presets** | Save, duplicate, and load your designs. |
| **Blockbench support** | Load `.bbmodel` muzzles and see saved changes live. |
| **Multiplayer** | Other players with the mod can see your mouth design. |

## Installation

1. Download the JAR for your mod loader and Minecraft version from [GitHub Releases](https://github.com/animadia/VocalMouth/releases/latest).
2. Put the JAR into your Minecraft `mods` folder.
3. Launch the game and press **K** to open the VocalMouth menu. It follows your Minecraft language (English or Indonesian).
4. Press **F5** to see your character's mouth.

> **Multiplayer note:** The server or LAN host also needs VocalMouth for custom designs to be shared. Without it, other players see the default mouth. Plugin servers such as Paper are not supported.

## Customize with Blockbench

In **Furry** mode:

1. Press **K** and open **Blockbench**.
2. Edit the current muzzle, or place your own `.bbmodel` file in `config/vocalmouth/model/`.
3. Keep the cubes inside folders named `grup1` (upper) and `grup2` (lower).

Cube rotation is supported. Folder rotation and meshes are currently ignored.

## Requirements

- **Minecraft Java:** 26.1.2, 26.2, 26.3, or 26.4.1
- **Java:** 25
- **Mod loader:** Fabric with Fabric API, NeoForge, or Forge
- **Optional:** [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat)

## Compatibility status

All builds compile. NeoForge, Forge, Minecraft 26.2+ and multiplayer sharing have not yet been verified in-game.

If something does not work as expected, please [open an issue](../../issues) with your Minecraft version, mod loader, and a short description of the problem.

## Project links

- [VocalMouth website](https://animadia.github.io/VocalMouth/)
- [Latest releases](https://github.com/animadia/VocalMouth/releases/latest)
- [Issues and bug reports](../../issues)
- [Source code](../../)

## License

VocalMouth is released under [CC0 1.0](LICENSE).

---

<p align="center">
  <sub>Made with <strong>Claude Sonnet 5.6</strong>, from prompts written by <a href="https://www.youtube.com/@Augies1808">Augies1808</a>.</sub>
</p>
