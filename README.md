# Minecraft Inbedev

A modded version of the final Minecraft Indev build (**Indev `in-20100223`**) built around a single waking island and nested **Dreams**: craft a bed to sleep and save your island, drift into weighted Dreams (Normal Dreams, Sweet Dreams in Paradise, and Nightmares in Hell), and view illuminated snapshots of your waking world and dreams in **Day Dreams**.

## Core Gameplay Loop

1. **One permanent waking world per instance:** Click **Continue** on the title screen to resume your waking world — or generate your one default island (`Island` / `Square` / `Normal 256×256×64` / `Normal`) on a fresh instance. There is no delete or "Generate new world" button; to start a brand-new waking world, create a new launcher instance.
2. **Sleep to save & enter a Dream:** Manual saving is disabled. Crafting and sleeping in a bed at night saves your waking world (`save.mclevel` + illuminated `save.png`) and immediately drops you into **Dream Layer 1**.
3. **Instant death while awake:** Any death in the waking world skips the death screen and immediately returns you to your last waking save (`save.mclevel`). The horizontal world border behaves like vanilla Indev (no border death).
4. **Navigating Dream Layers (3 directions, no death screens):**
   - **Down (`Layer N → N+1`):** Sleep in a bed (allowed at any time of day inside a dream) to **save** that dream's progress + screenshot and descend one layer deeper.
   - **Up (`Layer N → N-1`):** **Die** (mobs, lava, fall damage, drowning, or falling into the bottom void `y <= 0`) for an instant "kick" that wakes you up one shallower layer (returning to your waking world from Layer 1).
   - **Sideways (`Layer N → Layer N`):** Cross past the **horizontal `X`/`Z` border** of a dream and stay outside for **2.5 seconds** to drift into another dream on the same layer (returning inside the border cancels).

## Features

- **16-Color Indev Wool Beds (`BlockBed` / `ItemBed`) & Dream Biasing**
  - Craft a bed with **3 wool/cloth** (any of Indev's 16 wool colors) across a row on top of **3 wood planks** in a crafting table. The bed inherits the majority/center wool color in-world and in your inventory, drops the matching colored bed when broken, and supports 4 horizontal orientations with linked breaking.
  - Switching your hotbar to a bed briefly fades in its color and dream affinity above the hotbar (e.g., `Yellow Bed (Sweet)`, `Red Bed (Nightmare)`, `Gray Bed (Balanced)`).
  - **Dyeing & Blending All 16 Indev Wool Colors in Survival:** Combine any wool block with a natural item in crafting: **Rose** → Red, **Brown Mushroom** → Orange, **Dandelion** → Yellow, **Sapling** → Green, **Leaves** → Spring Green, **Diamond** → Cyan, **Glass** → Capri, **Gunpowder** → Purple, **Red Mushroom** → Rose, **Coal** → Dark Gray, **Cobblestone** → Gray, **Feather** → White. Blend 2 wool colors (outputs 2 wool) for the remaining 4 Indev colors: **Yellow + Green** → Chartreuse, **Cyan + Purple** → Ultramarine, **Cyan + Rose** → Violet, **Purple + Rose** → Magenta.
  - **Bed Color & Bedroom "Dream Shrines" Tilt Your Dreams:**
    - **Gray (default sheep wool):** Balanced (**50% Normal / 25% Sweet / 25% Nightmare**).
    - **Yellow, White, Cyan, Capri, Ultramarine, Violet, Magenta, Rose:** Sweet-leaning (**55% Sweet / 35% Normal / 10% Nightmare**).
    - **Red, Orange, Purple, Dark Gray:** Nightmare-leaning (**55% Nightmare / 35% Normal / 10% Sweet**).
    - **Green, Chartreuse, Spring Green:** Normal/Woods-leaning (**70% Normal / 15% Sweet / 15% Nightmare**).
    - **Bedroom Dream Shrines** (blocks built within 4 blocks of your bed): **Bookshelves** boost dream memory (up to 3× weight for revisiting familiar dreams), **Flowers** tilt sweeter, **Obsidian/Fire/Lava** tilt darker, and **Gold/Diamond blocks** boost rare surreal anomalies and deep dream souvenirs.
- **Night Sleeping Mechanics**
  - Right-click a bed at night to smoothly ease down onto the pillow (checks daytime, reach distance, and nearby hostile mobs on Easy/Normal/Hard).
  - Smooth darkening sleep screen subtly tinted by your bed's wool affinity, with a **Leave Bed** button (`ESC` or clicking wakes up early without advancing time or saving).
  - Sleeping through the night (~5 seconds) advances time to morning, updates your spawn point, overwrites `inbedev-saves/save.mclevel`, updates the illuminated `inbedev-saves/save.png`, and descends into **Dream Layer 1**.
- **Weighted Nested Dreams (Accessed Only During Sleep)**
  - **1. Category Roll:** When entering a dream, the game first rolls the dream type (**50% Normal Dream** [75% Normal / 25% misty Woods], **25% Sweet Dream** [Paradise], or **25% Nightmare** [Hell], tilted by the color of the bed you slept in).
  - **2. Weighted Selection by Dream Score:** Every saved `.mclevel` dream tracks a **score** starting at `1`, which increments by **`+1` each time it is entered in a dream**. The game filters saved dreams of the rolled category and picks randomly weighted by each dream's score, while a **brand-new world** of that category gets weight `sum(existing scores) + 1` — giving empty categories a 100% chance of generating fresh worlds and smoothly settling toward a 50/50 split between recurring dreams and brand-new dreams.
  - **3. Uniform World Generation Across All Layers:** Every dream layer uses the exact same generation rules — Indev's **Small** (128) or **Normal** (256) sizes across all four world types (`Island`, `Inland`, `Floating`, `Flat`, equal 25% each) and all three shapes (`Square`, `Long`, `Deep`, equal 1/3 each).
  - **4. Seamless Zero-Loading-Screen Transitions:** A background preloader (`InbedevWorldPreloader`) continuously pre-rolls and pre-builds every reachable next world in memory (`Waking`/`Up`, `Down` dream matched to your bed color & bedroom shrine, and `Sideways` dream — avoiding repeating the dream you're currently standing in). Sleep captures split cleanly at tick 95 (behind closed eyes) before the tick-100 world swap, brand-new dream captures defer behind the opaque transition veil, and Day Dream PNGs write asynchronously — so there are **never any loading screens** anywhere in the game.
  - **5. Dream Atmosphere, Depth Drift, Audio/Music Pitch, & Surreal Anomalies:**
    - **Normal Dreams:** The sun and moon arc **backwards** across the sky, faint silver twilight motes drift gently, and both world SFX and **C418 background music** shift subtly detuned (`0.95×` / `0.96×` pitch).
    - **Sweet Dreams:** Clouds drift **3×–5× faster** overhead, golden sunlight and sky-pastel motes float upward, audio & C418 music sound bright and airy (`1.10×` / `1.05×` pitch), and **euphoric low-gravity & fall cushioning** make jumping joyful while keeping Sweet Dreams naturally hard to leave; waking up heals you to full health with a warm bright fade and bedside sparkle echo.
    - **Nightmares:** Heavy low **crimson fog** closes in, ash wisps and glowing embers float through the air, audio & C418 music drop low and haunting (`0.84×` / `0.88×` pitch), and **forgotten Indev Giants (`EntityGiantZombie`)** occasionally stalk the crimson mist; waking up jolts you awake with a crimson flash, low thud, and bedside ember echo.
    - **Depth Drift & Time Dilation (Layers 2 → 4+):** World generation stays identical across all layers, while deeper layers intensify audio/music pitch drift, particle density, cloud/fog intensity, and sky time speed (`1.5×` → `3×`).
    - **False Awakenings (*Inception*):** Rarely when entering a Normal Dream, the game silently clones your own Waking Island (`save.mclevel`) into a dream — same house, same sunrise, until you notice the backwards sun and detuned audio (never modifying your real save).
    - **Liminal Anomalies, Deep Dream Souvenirs & Sleepwalking:** Newly generated dreams can contain eerie unexplained landmarks (a solitary empty bed, a flower/mushroom ring, or a tall obsidian monolith). Waking all the way back from deep layers (`Layer 3+`, or `Layer 2+` with Gold/Diamond shrine) can rarely leave a harmless Indev curiosity souvenir (**Sponge**, **Mossy Cobblestone**, **Cog**, or blended wool) in your inventory or wake you up **sleepwalking** outside facing the sunrise.
    - **Recurring Dreams (`3x+`, `5x+`):** Frequently dreamt worlds intensify their ambient particles and display as **Recurring** in Day Dreams.
  - **6. Instant Initial Save & Theme-Colored Starter Bed:** Every newly generated dream spawns with a bed inside the starter house (Gray in Normal Dreams, Yellow in Sweet Dreams, Red in Nightmares) and immediately saves its initial `world.mclevel`, `map.png`, and `meta.txt` on entry — so it appears right away in **Day Dreams** and is never lost even if you die or drift sideways immediately.
  - **7. Moving Between Dream Layers:**
    - **Sleep in a bed (Down):** Saves your changes and updates the dream's Day Dream screenshot (morning daylight for Normal/Woods, Paradise daylight for Sweet Dreams, authentic Hell brightness for Nightmares), then descends to **`Layer N + 1`**.
    - **Die or fall into bottom void `y <= 0` (Up / Kick):** Instantaneously wakes you up to **`Layer N - 1`** (or back to your waking world from Layer 1) without saving unslept dream changes.
    - **Cross past the horizontal `X`/`Z` border for 2.5s (Sideways):** Stepping outside a dream's border fades in a dreamy mist countdown and after 2.5 seconds transports you into a different dream on the **same `Layer N`** via the weighted dream algorithm (stepping back inside cancels).
- **Day Dreams (Screenshots, Pinning, Filtering, Zoom, Naming, Stats & `.mclevel` Export)**
  - Open **Day Dreams** from the title screen or pause menu (`ESC`, when not dreaming) to browse a **single softly vignetted isometric screenshot** for your Waking Island and every saved dream (Normal, Sweet Dream, or Nightmare), along with each dream's pin star (`*`), custom name, world type/shape, category, dream count (`Dreamt Nx` / `Recurring Nx`), world dimensions (`128x128x64`, `256x256x64`, etc.), cumulative playtime, origin bed color (`Yellow Bed`), deepest visited layer (`Layer N`), and lifetime waking stats (**Waking playtime**, **Max Layer**, and total dream visits).
  - Use **mouse scroll**, arrow keys, or **`Home` / `End`** to navigate, click the map (or press **`F`** / **`Z`**) for a **clean fullscreen zoom**, click **`Pin`** to star favorites, cycle **`Show: All` / `Normal` / `Sweet` / `Nightmare` / `Pinned`**, toggle **`Sort: Recent` / `Sort: Dreamt`**, click **`Rename`**, and click **`Open .mclevel`** to open the save folder in your OS file manager with the `.mclevel` file highlighted. *(Walking inside dream worlds happens only via Dreams during sleep.)*
  - Screenshots auto-refresh if opened right after a background capture completes, your waking world's illuminated isometric map (`inbedev-saves/save.png`) serves as the **Main Menu background**, and Main Menu splash lines dynamically reflect your dream journal stats.
- **Controls, Guide & Immersive UI**
  - Default **Inventory** keybind changed from `I` to **`E`**.
  - Minimal top-left HUD (`Minecraft Inbedev v1.0.6`) keeps dream identity atmospheric in-game, while the pause menu (`ESC`) shows your current Dream Layer/name and includes a built-in **Guide** button (plus subtle one-time chat tips on first world creation and first dream entry).

## Save Folder Layout

```text
inbedev-saves/
  save.mclevel                          # Permanent waking world save (never modified by dreams)
  save.png                              # Illuminated waking world isometric map (Main Menu background)
  waking_meta.txt                       # Waking playtime, deepest dream layer reached, dream visits, & last bed color
  dreams/                               # Remembered dreams (Normal / Sweet Dream / Nightmare)
    normal_YYYY-MM-DD_HH-mm-ss/
      world.mclevel                     # Playable .mclevel save (initial save on entry; updated when sleeping deeper)
      map.png                           # Single isometric screenshot (daylight for Normal/Sweet, authentic Hell brightness for Nightmares)
      meta.txt                          # Category, score, origin, description, name, size, playtime, pinned flag, bed color, & deepest layer
```

## How to Play

Download the latest files from the **[Releases](https://github.com/axiomgrid/inbedev/releases/latest)** page, or import directly by URL:

### Option 1: Prism Launcher / MultiMC — Direct URL Import (recommended)
1. In **Prism Launcher** or **MultiMC**, click **Add Instance → Import**, paste this URL, and click **OK**:
   ```text
   https://github.com/axiomgrid/inbedev/releases/latest/download/inbedev-1.0.6-in-20100223.zip
   ```
2. Ensure **Java 8** is configured in Prism (**Settings → Java → Auto-detect** or enable **Auto-download Java** — the instance requests `jre-legacy` / Java 8).
3. Click **Launch**. Prism automatically fetches vanilla Indev `in-20100223`, LWJGL 2, LaunchWrapper, and sound assets, and applies `inbedev-1.0.6-in-20100223.jar`.
4. Saves live in your instance's `.minecraft/inbedev-saves/`.

### Option 2: Prism Launcher / MultiMC — Zip Download
1. Download [`inbedev-1.0.6-in-20100223.zip`](https://github.com/axiomgrid/inbedev/releases/latest/download/inbedev-1.0.6-in-20100223.zip).
2. Drag and drop the `.zip` onto **Prism Launcher** or **MultiMC** (or click **Add Instance → Import** and browse to the file).
3. Ensure **Java 8** is configured in Prism and click **Launch**.
4. Saves live in your instance's `.minecraft/inbedev-saves/`.

### Option 3: Betacraft Launcher — Manual Jar Mod
1. Select **Indev `in-20100223`** in **Betacraft Launcher** (using **Java 8**).
2. Download [`inbedev-1.0.6-in-20100223.jar`](https://github.com/axiomgrid/inbedev/releases/latest/download/inbedev-1.0.6-in-20100223.jar) and add it as a Jar Mod in the instance's Mods settings.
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
   This outputs `dist/inbedev-1.0.6-in-20100223.zip` and `dist/inbedev-1.0.6-in-20100223.jar`.

*(When making edits inside `workspace/minecraft/src/`, run `python scripts/export_patches.py` to update `mod/src/` and `mod/patches/inbedev.patch`.)*

---

*NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.*
