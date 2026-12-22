# Minecraft Inbedev

A modded version of the final Minecraft Indev build (**Indev `in-20100223`**) built around a single-world survival loop: craft a bed to sleep and save your island, respawn at your last bed on normal death, or step off the world border to retire your island forever into an **Archive** of day/night progress slideshows and explorable read-only museum saves.

## Core Gameplay Loop

1. **One world at a time:** Click **Continue** on the title screen to resume your current world — or immediately generate a new default island (`Island` / `Square` / `Normal 256×256×64` / `Normal`) if none exists yet. There is no manual delete button.
2. **Sleep to save:** Manual saving is disabled. Crafting and sleeping in a bed at night is the only way to save progress after initial world creation. Each completed sleep records both a **night** and a **daylight** isometric map into that island's slideshow.
3. **Normal death → Respawn:** Dying to mobs, lava, falling, or drowning shows **Respawn** only, returning you to your last save (your last bed wake-up, or Day 1's initial save).
4. **World border → Retire the world:** Reaching the edge of the world kills you immediately and shows **Generate new world** only. Starting a new world archives your island's full day/night slideshow, final night/day maps, and final `.mclevel` save into the **Archive**, overwrites the active save, and drops you onto a new island.

## Features

- **Beds (`BlockBed` / `ItemBed`)**
  - Craft a bed with **3 wool/cloth** (any color combination) across a row on top of **3 wood planks** in a crafting table.
  - 2-block-long red bed with classic textures, 4 horizontal orientations, and linked breaking (breaking either half drops 1 bed item).
- **Night Sleeping Mechanics**
  - Right-click a bed at night to lie down (checks daytime, reach distance, and nearby hostile mobs on Easy/Normal/Hard).
  - Smooth darkening sleep screen with a **Leave Bed** button (`ESC` or clicking wakes up early without advancing time or saving).
  - Sleeping through the night (~5 seconds) captures a **night** isometric screenshot right before advancing time to morning, updates your spawn point, overwrites `inbedev-saves/save.mclevel`, captures a paired **daylight** isometric screenshot, and updates `inbedev-saves/save.png`.
- **Archive, Day/Night Slideshows & Read-Only Island Visits**
  - Click **Archive** on the title screen to browse **one page per island**, covering both your **Current Island** and every **Abandoned Island** (`< Island` / `Island >` or Up/Down keys).
  - Step through each island's build history with **`< Prev Shot` / `Next Shot >`** (Left/Right keys) and flip between **`View: Day`** and **`View: Night`** (`Space` or `T`) to compare your island in sunlight vs. nighttime torchlight.
  - **Visit Island (Read-Only):** Load back into any archived island's final `.mclevel` in-game to walk through your houses, caves, and chests — nothing ever saves, sleeping is disabled, and `ESC` offers **Return to Archive**.
  - **Open `.mclevel`:** Open the island's save folder directly in your OS file manager with the `.mclevel` file highlighted so you can back up, inspect, or share it.
  - Every active save's latest daylight isometric map (`inbedev-saves/save.png`) also serves as the **Main Menu background**. *(Legacy v1.0.0 screenshots in `previous-worlds/` remain viewable automatically.)*
- **Controls & UI**
  - Default **Inventory** keybind changed from `I` to **`E`**.
  - Version label (`Minecraft Inbedev v1.0.1 (in-20100223)`) displayed in the top-left of the title screen and in-game HUD.

## Save Folder Layout

```text
inbedev-saves/
  save.mclevel                          # Active world save (overwritten on bed wake-up or new world)
  save.png                              # Active world latest daylight isometric map (Main Menu background)
  current-island/                       # Active island's progress slideshow
    0001_day.png                        # Day 1 creation map
    0002_night.png                      # Sleep #1 night map
    0002_day.png                        # Sleep #1 morning map
    ...
  archive/                              # Retired islands (one folder per island)
    island_YYYY-MM-DD_HH-mm-ss/
      world.mclevel                     # Final .mclevel save (used by Visit Island & Open .mclevel)
      0001_day.png                      # Preserved slideshow frames + final night/day maps
      ...
```

## How to Play

Download the latest files from the **[Releases](https://github.com/axiomgrid/inbedev/releases/latest)** page, or import directly by URL:

### Option 1: Prism Launcher / MultiMC — Direct URL Import (recommended)
1. In **Prism Launcher** or **MultiMC**, click **Add Instance → Import**, paste this URL, and click **OK**:
   ```text
   https://github.com/axiomgrid/inbedev/releases/latest/download/inbedev-1.0.1-in-20100223.zip
   ```
2. Ensure **Java 8** is configured in Prism (**Settings → Java → Auto-detect** or enable **Auto-download Java** — the instance requests `jre-legacy` / Java 8).
3. Click **Launch**. Prism automatically fetches vanilla Indev `in-20100223`, LWJGL 2, LaunchWrapper, and sound assets, and applies `inbedev-1.0.1-in-20100223.jar`.
4. Saves live in your instance's `.minecraft/inbedev-saves/`.

### Option 2: Prism Launcher / MultiMC — Zip Download
1. Download [`inbedev-1.0.1-in-20100223.zip`](https://github.com/axiomgrid/inbedev/releases/latest/download/inbedev-1.0.1-in-20100223.zip).
2. Drag and drop the `.zip` onto **Prism Launcher** or **MultiMC** (or click **Add Instance → Import** and browse to the file).
3. Ensure **Java 8** is configured in Prism and click **Launch**.
4. Saves live in your instance's `.minecraft/inbedev-saves/`.

### Option 3: Betacraft Launcher — Manual Jar Mod
1. Select **Indev `in-20100223`** in **Betacraft Launcher** (using **Java 8**).
2. Download [`inbedev-1.0.1-in-20100223.jar`](https://github.com/axiomgrid/inbedev/releases/latest/download/inbedev-1.0.1-in-20100223.jar) and add it as a Jar Mod in the instance's Mods settings.
3. Saves live in your instance's `.minecraft/inbedev-saves/`.

## Building from Source

This repository contains only original source files (`mod/src/`), unified patches (`mod/patches/`), texture-patching/packaging scripts (`scripts/`), and tests (`tests/`) — no Mojang game files or decompiled vanilla sources are included.

**Requirements:** JDK 8, Python 3, and [RetroMCP-Java v1.2](https://github.com/MCPHackers/RetroMCP-Java/releases).

1. Place `RetroMCP-Java-CLI.jar` in `workspace/` and set up Indev `in-20100223`:
   ```powershell
   cd workspace
   java -jar RetroMCP-Java-CLI.jar setup in-20100223
   java -jar RetroMCP-Java-CLI.jar decompile
   cd ..
   ```
2. Apply Inbedev's source files, patches, extra mappings, and procedurally generated bed textures:
   ```powershell
   python scripts/apply_mod.py
   python scripts/patch_textures.py
   ```
3. Recompile, reobfuscate, and package the release files into `dist/`:
   ```powershell
   cd workspace
   java -jar RetroMCP-Java-CLI.jar recompile
   java -jar RetroMCP-Java-CLI.jar reobfuscate
   cd ..
   python scripts/package_dist.py
   ```
   This outputs `dist/inbedev-1.0.1-in-20100223.zip` and `dist/inbedev-1.0.1-in-20100223.jar`.

*(When making edits inside `workspace/minecraft/src/`, run `python scripts/export_patches.py` to update `mod/src/` and `mod/patches/inbedev.patch`.)*

---

*NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.*
