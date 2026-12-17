# BlockPhone

A smartphone for Minecraft. Press **P** to pull out your phone and call friends, send texts, scroll short videos, share screenshots and play two mini-games, all styled in Minecraft's pixel look.

**Minecraft 1.21.11 · Fabric · English & German**

![Home screen and settings](docs/home-and-settings.png)

## Features

| App | What it does |
| --- | --- |
| **Blockruf** (Phone) | Call other players on the server by name. They see an incoming-call screen with your skin and can accept or decline. With [Simple Voice Chat](https://modrinth.com/plugin/simple-voice-chat) installed you actually talk to each other in a private call. |
| **Pixel-SMS** | Text other online players. New messages show a notification on screen. |
| **Crafttok** | Short vertical videos: built-in clips plus clips players record in-game. Swipe, like and comment. |
| **Minegram** | Take a photo of your world, add a caption and share it. Everyone on the server sees it and can like and comment. |
| **Snake** | Classic Snake in landscape mode. Golden apples are worth 3 points; your best score is saved. |
| **Jump and Run** | A platformer with three difficulties, coins, power-ups and a shop with 20 characters. |
| **Settings** | 20 phone colors and the language (English, German, or same as Minecraft). |

- **The phone in your hand:** while the phone is open, it is shown in your offhand, in first person and for other players with the mod. It is only a visual: your real offhand item stays where it is, so a shield still blocks as usual. Players without the mod see nothing.
- **Rebindable key:** the phone opens with **P** by default. Change it in *Options → Controls → BlockPhone*.
- **Saved on the server:** Minegram and Crafttok posts are stored with the world and survive restarts.

![Jump and Run](docs/jump-and-run.png)

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/) for Minecraft **1.21.11**.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) into your `mods` folder.
3. Download `blockphone-1.0.0.jar` from the [Releases](../../releases) page and put it into your `mods` folder.

**Multiplayer:** the mod must be installed on the **server** too, or calls, texts and posts won't work.

**Voice calls:** install **Simple Voice Chat** on the server and for every player. Without it, calls still connect but have no audio.

> Minecraft also uses **P** for *Social Interactions*. On first launch BlockPhone unbinds it there, so the phone opens. You can rebind both keys in the controls menu.

## Building from source

Requires Java 21.

```bash
./gradlew build
```

The finished mod is in `build/libs/`.

## Compatibility

| | |
| --- | --- |
| Minecraft | 1.21.11 |
| Mod loader | Fabric (Loader 0.17.0 or newer) |
| Required | Fabric API |
| Optional | Simple Voice Chat (for audio in calls) |
| Languages | English (default), German |

![The phone in a player's offhand](docs/offhand.png)

