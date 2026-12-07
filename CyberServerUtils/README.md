# CyberServerUtils

CyberServerUtils is a Paper 26.3 server utilities plugin for the Cyber network: timed entity clearing with lost item
recovery, a laggy chunk finder, `/lag`, `/reboot`, maintenance mode and a `/server` menu.

Based on the Entity Clearing and Chunk Finder modules of ClearLaggEnhanced, rebuilt in the Cyber style (one small
config, no menu config files, all text in `Messages.java`).

## Features

- **Entity clearing**: clears unprotected entities every 15 minutes (configurable).
  - Warnings: chat at 60s and 15s, action bar at 60s and 30s, then a live action bar countdown from 15s and a
    message after the clear. Players can turn the chat messages or the action bar off in CyberSurvival's
    `/settings` -> General. The warning times are fixed in the code.
  - Players can't drop items in the last 15 seconds, and are frozen for the last 3 (title on screen; no moving,
    building, interacting, attacking or taking damage; commands still work).
  - Players are never cleared. Named, tamed, bred, NPC and showcase mobs, mobs in boats, player heads and a list of
    entity types (villagers, golems, armour stands, displays, frames...) are protected. Bred babies are tagged when
    they're born, so `protect.bred-mobs` only covers mobs bred while the plugin is installed.
- **Lost items**: cleared items are kept for 10 minutes so staff can take them or give them back with `/lostitems`.
  Each item shows who dropped it (and whether it was a death drop), where and when.
- **Chunk finder**: `/laggychunks` lists every chunk with 50+ entities inside any online player's view distance,
  across all worlds, showing who is rendering it. Click to teleport. Staff are also alerted automatically when any
  loaded chunk goes over 100 entities.
- **`/lag`**: TPS, MSPT, memory, and loaded chunks, entities and players per world (hover a world for its top entity
  types), plus the time until the next clear.
- **Reboot**: `/reboot` starts a 60 second countdown (live action bar, chat and a bell at 60/30/15/10/5/3/2/1), then
  restarts the server. Everyone is frozen for the last 5 seconds. Moved here from CyberSurvival.
- **Maintenance mode**: Cyber's own whitelist. While on, only staff (`cyber.maintenance.bypass`) and players on the
  maintenance list can join, and turning it on kicks everyone else. It stays on across restarts.
- **Server menu**: `/server` opens the same server selector as the hub, so players can switch servers from survival.

## Setup

1. **Install.** Put `CyberServerUtils-1.0.jar` in `plugins/` and start the server once to create
   `plugins/CyberServerUtils/config.yml`.
2. **Restart script.** `/reboot` uses the server's restart, so set `restart-script` in `spigot.yml` (or your host's
   auto-restart) so the server comes back up.
3. **Whitelist.** Keep `white-list=false` in `server.properties` and use `/maintenance` instead. Using vanilla
   `/whitelist` shows a message pointing to `/maintenance`.
4. **Give permissions.** Players can already see `/clearlag`, the safe mob list and `/server`. Everything else is
   op-only. A typical staff setup:
   ```
   /lp group <staff> permission set cyber.maintenance.bypass true
   /lp group <staff> permission set cyber.lostitems true
   /lp group <staff> permission set cyber.lag true
   /lp group <staff> permission set cyber.laggychunks true
   /lp group <staff> permission set cyber.laggychunks.alerts true
   /lp group <admin> permission set cyber.clearlag.admin true
   /lp group <admin> permission set cyber.restart true
   /lp group <admin> permission set cyber.maintenance true
   ```
   Clicking a chunk in `/laggychunks` or a lag alert runs the server's normal `/tp` (for example EssentialsX), so
   staff also need that permission.

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.clearlag` | `/clearlag` (time until the next clear) and `/clearlag safemobs` | everyone |
| `cyber.clearlag.admin` | `/clearlag now` and `/clearlag status` | op |
| `cyber.clearlag.bypass` | dropping items right before a clear (the freeze has no bypass) | nobody |
| `cyber.lostitems` | `/lostitems` | op |
| `cyber.laggychunks` | `/laggychunks` | op |
| `cyber.laggychunks.alerts` | receiving automatic laggy chunk alerts | op |
| `cyber.lag` | `/lag` | op |
| `cyber.restart` | `/reboot` and `/reboot cancel` | op |
| `cyber.maintenance` | `/maintenance` | op |
| `cyber.maintenance.bypass` | joining during maintenance (give this to staff) | op |
| `cyber.server` | `/server` | everyone |
| `cyber.admin` | `/serverutils reload` | op |

## Commands

- `/clearlag` (alias `/lagclear`): time until the next entity clear
- `/clearlag safemobs` (also `safe`, `whitelist`, `protected`): the mobs that are never cleared
- `/clearlag now`: jumps the countdown straight to 10 seconds (normal warnings, drop lock and freeze), then clears,
  resets the timer and shows you the top entity types cleared
- `/clearlag status`: next clear, interval, drop lock and freeze times
- `/lostitems [player]`: items removed by clears, newest first, optionally only one player's drops. Left-click takes
  an item, right-click gives it straight back to whoever dropped it (if they're online and have room).
- `/laggychunks` (alias `/chunkfinder`): the laggy chunk menu, most entities first, 45 per page. Each grass block
  shows the world, centre, entity count, who is rendering it and the top entity types. Click one to teleport to a
  safe spot in its middle; the clock rescans. A chunk in another world teleports you to a player rendering it.
- `/lag` (alias `/performance`): server performance
- `/reboot`: 60 second reboot countdown. `/reboot cancel` stops it.
- `/maintenance on|off`: turn maintenance on or off
- `/maintenance add|remove <player>`: add or remove someone from the maintenance list. Players who have never joined
  can be added too (the name is looked up).
- `/maintenance list`: who is on the list
- `/server` (aliases `/servers`, `/serverselector`): the server menu
- `/serverutils reload` (alias `/csu`): reloads `config.yml` and restarts the clear timer

## Configuration

- `config.yml`
  - `entity-clearing`: `enabled`, `interval` (seconds, default `900`), `protect` toggles, `worlds` (empty = all),
    entity `whitelist`, `item-whitelist`, `sound`, `drop-lock` (15), `freeze` (3), `console`, and `lost-items`
    (`enabled`, `keep-minutes`, `max-items`; kept in memory only, gone on restart)
  - `chunk-finder`: `enabled`, `entity-threshold` (50), and `alerts` (`threshold` 100, `check-seconds`,
    `cooldown-minutes` per chunk)
- `maintenance.yml`: whether maintenance is on and who can join. Names typed in by hand work too
  (`players: [Name1, Name2]`); the UUID is filled in when they join. There are no MOTD changes, since Velocity
  answers server list pings.
- `Messages.java`: all messages, colours and the warning sound.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberServerUtils-1.0.jar`.

## Authors

SBPro, with Claude. Original modules from ClearLaggEnhanced.
