# CyberHomes

CyberHomes is a Paper 26.3 homes plugin for the Cyber network. Players get up to 7 named homes, managed from a bed
menu, with the number of homes set by rank.

## Features

- **Homes menu**: `/homes` shows a bed for each home slot (1-7) with a button under it. Click a bed to teleport to that
  home. Click an empty slot's button to set a home where you're standing. On a set home, left-click the button to
  delete it (with a confirm menu) or right-click to rename it.
- **Rename dialog**: renaming opens a dialog with a text box and Confirm/Cancel buttons (names up to 24 characters).
- **Teleport countdown**: 5 seconds with a sound. Moving cancels it; looking around doesn't.
- **Rank limits**: each slot needs `cyber.homes.<number>`. Slots you can't use are shown as locked.
- **Survival worlds only**: homes can only be set in `world`, `world_nether` and `world_the_end`.
- **Staff view**: `/homes view <player>` shows another player's homes (read-only) and lets staff teleport to them.

## Setup

1. **Install.** Put `CyberHomes-1.0.jar` in `plugins/` and restart the server.
2. **Give home slots.** Everyone has 2 homes by default. Give more to ranks:
   ```
   /lp group <rank> permission set cyber.homes.3 true
   /lp group <rank> permission set cyber.homes.4 true
   ```
   A player's home count is the highest `cyber.homes.<number>` they have, up to 7.
3. **Staff.** Give staff `cyber.homes.staff` to view other players' homes.

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.homes.1`, `cyber.homes.2` | home slots 1 and 2 | everyone |
| `cyber.homes.3` ... `cyber.homes.7` | home slots 3 to 7 | op |
| `cyber.homes.staff` | `/homes view <player>` | op |
| `cyber.admin` | `/homes reload` | op |

## Commands

- `/homes`: opens the homes menu
- `/homes <home>`: teleport to a home by name
- `/homes view <player>`: view another player's homes (staff)
- `/homes reload`: reload `homes.yml`
- `/sethome <name>` (aliases `/createhome`, `/addhome`): set a home where you're standing in the first free slot
- `/delhome <name>` (aliases `/deletehome`, `/removehome`): delete a home

## Configuration

- `homes/data/homes.yml`: generated. Every player's homes, saved after every change.
- `HomesManager.java`: `ALLOWED_WORLDS` (where homes can be set) and `MAX_HOMES` (7).
- `TeleportManager.java`: the 5 second countdown.
- `Messages.java`: all text, menu items, colours and sounds.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberHomes-1.0.jar`.

## Authors

SBPro, with Claude.
