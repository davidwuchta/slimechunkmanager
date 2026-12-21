# Slime Chunk Manager

[![Modrinth Downloads](https://img.shields.io/modrinth/dt/slimechunkmanager?logo=modrinth&label=Downloads)](https://modrinth.com/mod/slimechunkmanager)
[![Minecraft Version](https://img.shields.io/badge/dynamic/json?url=https%3A%2F%2Fapi.modrinth.com%2Fv2%2Fproject%2Fslimechunkmanager&query=%24.game_versions%5B-1%3A%5D&label=Minecraft&color=blue)](https://modrinth.com/mod/slimechunkmanager)
[![Modrinth Version](https://img.shields.io/modrinth/v/slimechunkmanager?logo=modrinth&label=Latest)](https://modrinth.com/mod/slimechunkmanager/versions)
[![License: MIT](https://img.shields.io/github/license/davidwuchta/slimechunkmanager)](LICENSE)

**Slime Chunk Manager** is a lightweight, server-synchronized Fabric utility mod that gives you complete control over slime spawns in your world. Whether you are optimizing a massive slime farm or stopping slimes from taking over your underground base, it gives you the visual tools and spawn rules to manage them effortlessly.

![Slime Chunk Manager Overlay in action](https://cdn.modrinth.com/data/cached_images/a171ee178dd0d353b69d282dbe6923dd3e465710.jpeg)
*Enabled chunks are shown in green and disabled chunks in red (colors fully customizable).*

## Features

- **In-Game 3D Visualizer:** Press `J` (configurable) to toggle a 3D grid highlighting every Overworld slime chunk around you.
- **Instant Chunk Toggling:** Press `Y` (configurable) while inside a slime chunk to enable or disable slime spawns for that chunk, with color-matched action-bar feedback.
- **Freecam Compatible:** Toggling targets your active camera entity, so you can fly into distant chunks with Freecam or Spectator mode and toggle them without moving your player.
- **Granular Spawn Controls:** Independently configure **Block Swamp Surface Slimes** (Y 51–69, enabled by default) and **Max Underground Blocking Height** (default: Y 40) for disabled chunks.
- **Seamless Multiplayer Sync:** Built for dedicated servers—disabled chunks and spawn settings sync automatically on join and broadcast live to all connected players, while keeping your local singleplayer settings untouched after disconnecting.
- **Customizable Overlay:** Adjust **Overlay Render Distance**, toggle **Render Through Walls**, and customize border thickness, grid thickness, and RGBA colors for both enabled and disabled chunks.

## How It Works

Disabled chunks are saved per-world in `disabled_slime_chunks.json`. When Minecraft checks slime spawn rules in the Overworld, the mod blocks spawns inside disabled chunks according to your swamp surface and underground height settings, while leaving enabled chunks and the rest of the world completely unaffected.

## Download & Dependencies

Download official releases from **[Modrinth](https://modrinth.com/mod/slimechunkmanager)**.

- **Fabric API** — *Required (Client & Server)*
- **Cloth Config API** — *Required (Client & Server)*
- **Mod Menu** — *Optional (Client only — required to access the in-game settings screen)*

> **Multiplayer Note:** **Slime Chunk Manager**, **Fabric API**, and **Cloth Config API** must be installed on both the server and the client.

## Building from Source

Branches are organized by Minecraft version (`master` targets `26.4`; `26.3` targets `26.3`). Requires **JDK 25**.

```bash
git clone [https://github.com/davidwuchta/slimechunkmanager.git](https://github.com/davidwuchta/slimechunkmanager.git)
cd slimechunkmanager
./gradlew build
```

The compiled JAR is output to `build/libs/`.

## Issues & Feature Requests

Found a bug or have an idea for an improvement? Open an issue on the [Issue Tracker](https://github.com/davidwuchta/slimechunkmanager/issues).

## License

This project is licensed under the [MIT License](LICENSE).