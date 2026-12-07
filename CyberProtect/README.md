# CyberProtect

CyberProtect is a Paper 26.3 region protection plugin for the Cyber network. It protects spawns and the warzone with
simple regions and allow/deny flags in one file, a lightweight replacement for WorldGuard.

## Features

- **Regions**: a whole world (`*`) or a box between two corners, set in `regions.yml`. Overlapping regions use the one
  with the highest `priority` (1 lowest, 10 highest), so a small region can override a whole-world one.
- **Flags**: every region sets each flag to `allow` or `deny`:
  - Building: `block_break`, `block_place`
  - Interactions: `block_interact`, `doors`, `trapdoors`, `entity_interact`, `item_interact`, `windcharges`, `eat`
  - Combat: `pvp`, `projectile_damage`
  - Player damage: `fall_damage`, `fire_damage`, `lava_damage`, `drowning`, `suffocation`, `void_damage`
  - Player mechanics: `hunger`, `item_drop`, `item_pickup`
  - World mechanics: `explosions`, `mob_spawn_egg`, `mob_spawn_command` (`/summon`), `mob_spawn_natural` (every other
    spawn: natural, spawners, raids, breeding...), `block_burn`, `weather`
- **Builder bypass**: players with `cyber.builder` skip every player check, so builders can work on spawn. World events
  (explosions, burning, weather, mob spawns) are never bypassed.
- **Plays nicely**: every check runs last and skips events another plugin already cancelled.
- **Default regions**: `spawn` (the whole `SurvivalSpawn` world), `warzone` (the whole `warzone` world, PvP on) and
  `warzone-spawn` (the warzone's safe zone around 0, 0).

## Setup

1. **Install.** Put `CyberProtect-1.0.jar` in `plugins/` and start the server once to create
   `plugins/CyberProtect/regions.yml`.
2. **Set up regions.** Edit `regions.yml` (see [Configuration](#configuration)) and run `/cyberprotect reload`.
3. **Match CyberEvents.** If you use CyberEvents' warzone safe zone, make `warzone-spawn` cover the same area as the
   Warzone Wand selection.
4. **Give builders the bypass:**
   ```
   /lp group <builder> permission set cyber.builder true
   ```

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.builder` | bypassing every player flag (building, interacting, damage...) | op |
| `cyber.admin` | `/cyberprotect reload` | op |

## Commands

- `/cyberprotect reload`: reloads `regions.yml`

## Configuration

- `regions.yml`: each region under `regions.<name>` has:
  - `priority`: 1 (lowest) to 10 (highest)
  - `location.world`: the world name
  - `location.pos1` / `location.pos2`: corners as `"x y z"`, or `"*"` for both to cover the whole world
  - `flags`: every flag from [Features](#features) set to `allow` or `deny`
- `Messages.java`: all text and colours.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberProtect-1.0.jar`.

## Authors

SBPro, with Claude.
