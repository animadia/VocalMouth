<p align="center"><img src="src/main/resources/assets/vocalmouth/icon.png" width="160" alt="VocalMouth icon"></p>

# VocalMouth

VocalMouth is a Minecraft Java mod that gives player heads a moving mouth. When you send a chat message or talk
through Simple Voice Chat, your character's mouth moves with it. You can use a flat pixel mouth painted on the
face, or a 3D "furry" muzzle with an opening jaw.

## Purpose

Minecraft characters never move their mouths, so conversations, roleplay, machinima and streams can feel flat.
VocalMouth is made to show who is speaking and to let every player design their own mouth so it matches their skin.

## Features

- **Chat lip sync.** Messages are split into syllables with their own mouth shapes (A, I, U, E, O, M/P/B, NG and a
  neutral shape). The syllable rules are written for Indonesian and also work reasonably for other Latin-script text.
- **Voice lip sync** with [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat). The mouth follows how
  loud you are. It does not recognise individual vowels from audio.
- **Two styles.** A pixel mouth, or a 3D furry muzzle with adjustable jaw angles and per-vowel scaling.
- **In-game editor.** Paint each mouth shape or each muzzle face, mirror, move, undo, pick colors by HEX, RGB or
  directly from your skin, and adjust size and position.
- **Special words.** Give a word its own picture, for example a tongue-out face.
- **Two mouth sets**, `cowo` (male) and `cewe` (female).
- **Blockbench support.** The muzzle is a `.bbmodel` file you can edit outside the game.
- **Multiplayer sharing.** Other players who use VocalMouth see the look you designed.

## Requirements

| | |
|---|---|
| Minecraft Java Edition | 26.1.2, 26.2, 26.3 or 26.4.1 |
| Java | 25 |
| Mod loader | Fabric (with Fabric API), NeoForge or Forge |
| Optional | Simple Voice Chat, for voice lip sync |

## Installation

1. Install your mod loader for the Minecraft version you play.
2. Download the matching jar from [Releases](../../releases/latest), for example
   `VocalMouth-fabric-mc26.1.2-<version>.jar`.
3. Put it in the `mods` folder. Fabric users also need Fabric API.

## Usage

Press **K** to open the menu (you can change the key under Controls). Press F5 to see your own character.
The in-game menu is currently in Indonesian:

| Button | Meaning |
|---|---|
| Gerak dari chat | Move the mouth from chat messages |
| Gerak dari Voice Chat | Move the mouth from voice |
| Mode | Pixel mouth or furry muzzle |
| Edit: Mulut / Edit: Furry | Open the editor for the current mode |
| Bagikan ke pemain | Share your look with other players |
| Tes / Kirim ke chat | Preview a sentence / send it to chat |

Commands: `/vm tes <sentence>` previews a sentence, `/vm muat` reloads the config files,
`/vm cowo` and `/vm cewe` switch the mouth set.

In a single player world, choose **Open to LAN** if you want Simple Voice Chat to connect.

## Multiplayer

| Server has VocalMouth | What other VocalMouth users see |
|---|---|
| Yes (dedicated server or LAN host) | Your own shapes, special words, size, position and muzzle |
| No | The default pixel mouth, still moving with your chat and voice |

VocalMouth is optional on both sides: players without it can still join, and you can still join servers without it.
Plugin servers such as Paper cannot run this mod, so sharing is not available there.
Your design is sent only while **Bagikan ke pemain** is on. It contains mouth pictures, special words and muzzle
settings, not your chat or audio.

## Config files

| File | Contents |
|---|---|
| `config/vocalmouth.properties` | Menu settings |
| `config/vocalmouth.json` | Your painted mouth shapes and special words |
| `config/moncong.bbmodel` | Your muzzle model (groups `grup1` upper and `grup2` lower). Cube rotation is ignored. |

## Known limitations

- Fully tested combinations are limited. NeoForge, Forge, Minecraft 26.2 and newer, and multiplayer sharing have been
  build-checked but not verified in game. Please report problems in [Issues](../../issues).
- Very detailed custom muzzle models may be too large to share; others then see the built-in muzzle.
- Servers that reformat chat may not trigger chat lip sync for other players.

## Building

```sh
./gradlew build               # Fabric
./gradlew -p neoforge build   # NeoForge
./gradlew -p forge build      # Forge
```

## Credits and support

Created by **Augies1808**. Support the creator on [YouTube](https://www.youtube.com/@Augies1808).

Simple Voice Chat is a separate mod by henkelmax.

## License

[CC0 1.0](LICENSE)
