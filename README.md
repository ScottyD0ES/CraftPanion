# CraftPanion

A Fabric mod for **Minecraft Java Edition 26.4.1** that lets you recruit bipedal intelligent mobs as invulnerable workers who follow you, guard a marked post, return to your home bed, and head out on resource-gathering expeditions.

## Requirements
- **Minecraft Java Edition:** `26.4.1`
- **Mod Loader:** Fabric Loader `>= 0.20.1`
- **Dependency:** Fabric API (`0.170.0+26.4.1` or newer for `26.4.1`)
- **Java:** Java 25+

## Installing in Prism Launcher
1. Create (or edit) a **Minecraft 26.4.1** instance in Prism Launcher.
2. Under **Version**, install **Fabric Loader** (`0.20.1+`).
3. Under **Mods**, install **Fabric API** for `26.4.1`.
4. Drop `craftpanion-1.0.0.jar` from `build/libs/` (or the GitHub release) into the instance's **Mods** folder and launch!

## Features

### Recruitable Mobs
Configured via `#craftpanion:recruitable_workers` (strictly intelligent bipedal factions—no animals, creepers, undead, golems, endermen, or quadrupeds):
- **Village:** Villager, Wandering Trader
- **Illagers & Magic-users:** Pillager, Vindicator, Evoker, Witch, Illusioner
- **Nether:** Piglin, Piglin Brute

While employed:
- Workers are **invulnerable** and cannot die.
- Hostile recruits are **pacified** (won't attack you or villagers; Iron Golems won't attack them).
- **Piglins won't zombify** in the Overworld.
- Workers **never despawn** and are **owner-bound** in multiplayer.

### Craftable Items (Reusable)
- **Recruiting Seal** (`G` Gold Ingot, `E` Emerald, `P` Paper):
  ```
   G 
  GEG
   P 
  ```
  Right-click any eligible mob to recruit them (no per-worker cost).
- **Worker Ledger** (`G` Gold Ingot, `E` Emerald, `B` Book, `F` Feather):
  ```
   G 
  EBE
   F 
  ```
  Right-click in the air to view all your workers, track live expedition progress bars and ETAs, and remotely **Recall**, send to **Post**, send to **Bed**, or **Dismiss** them.

### Worker Menu & Expeditions
Right-click any of your workers to open the **Worker Menu**:
- **Follow Me** / **Stay Here**
- **Set Marked Location** / **Go to Marked Post**
- **Go Home (Last Bed)**
- **Collect Loot** (with pack preview)
- **Release** (returns mob to normal vanilla AI with a short grace period) or **Dismiss** (despawns worker after returning any stored loot)
- **Gather Resources:** Pick from **36 Quick Presets** or switch to the **Inventory** tab to choose almost any gatherable material, ore, block, crop, or food item you're carrying. Select quantity (`4`, `8`, `16`, `32`, `1x`–`4x` stacks, or `-`/`+`) and return destination (**Return to Me**, **Marked Location**, or **Home Bed**).

### Default Expedition Times (per full stack — sleeping advances trips!)
| Rarity Tier | Examples | Time per Full Stack | Handful (16x) |
| :--- | :--- | :--- | :--- |
| **Common** | Stone, Cobblestone, Logs, Dirt, Sand, Crops, Bread | **0.5 MC day** | ~0.13 MC day |
| **Uncommon** | Coal, Copper, Iron, Redstone, Lapis, Quartz, Cooked Food | **1.0 MC day** | ~0.25 MC day |
| **Rare** | Gold, Obsidian, Glowstone, Slime, Ender Pearls, Blaze Rods | **1.5 MC days** | ~0.38 MC day |
| **Valuable** | Diamond, Emerald, Ancient Debris, Shulker Shells | **2.5 MC days** | ~0.63 MC day |

All durations, limits, safety toggles, and the sample item blacklist can be customized in `config/craftpanion.json`.

## Building from Source
```bash
./gradlew build
```
The compiled mod jar is output to `build/libs/craftpanion-1.0.0.jar`.
