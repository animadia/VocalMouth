<p align="center"><img src="src/main/resources/assets/vocalmouth/icon.png" width="160" alt="VocalMouth icon"></p>

# VocalMouth

A Minecraft Java mod that moves your character's mouth when you chat or talk, so others can see who is speaking.

*Made with Claude Sonnet 5.6, from prompts written by [Augies1808](https://www.youtube.com/@Augies1808).*

## Install and use

1. Download the jar for your loader and version from [Releases](https://github.com/animadia/VocalMouth/releases/latest) and put it in `mods`.
2. Press **K** in game to open the menu (currently in Indonesian). Press F5 to see your mouth.

To share designs, the server or LAN host needs the mod too. Without it, others see the default mouth.
Plugin servers such as Paper are not supported.

## Features

- Lip sync from chat (syllable shapes tuned for Indonesian) and from [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) (vowel shapes a, i, u, e, o)
- Pixel mouth or 3D furry muzzle
- In-game editor with color picker, skin eyedropper and special words
- Save, duplicate and load presets
- Blockbench `.bbmodel` muzzle support, reloaded live when you save
- Multiplayer: others with the mod see your design

## Blockbench

In Furry mode, press **K** and open **Blockbench**. Edit the current muzzle directly, or drop your own `.bbmodel` into `config/vocalmouth/model/`.
Cubes must be inside folders named `grup1` (upper) and `grup2` (lower). Cube rotation works; folder rotation and meshes are ignored.

## Requirements

- Minecraft Java 26.1.2, 26.2, 26.3 or 26.4.1 (Java 25)
- Fabric with Fabric API, NeoForge, or Forge
- Optional: Simple Voice Chat

## Status

All builds compile, but NeoForge, Forge, Minecraft 26.2+ and multiplayer sharing are not yet verified in game.
Please report problems in [Issues](../../issues).

## License

[CC0 1.0](LICENSE)
