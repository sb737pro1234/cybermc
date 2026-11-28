# CyberServerUtils

CyberServerUtils is a Paper 26.2 server utilities plugin for the Cyber network. Right now it has two modules:

- **Entity clearing**: clears unprotected entities on a timer. Players get chat warnings (60s, 15s), action bar
  warnings (60s, 30s) and a live action bar countdown from 15s, then an action bar message after the clear. Players
  can turn the chat messages or the action bar off in CyberSurvival's `/settings` -> General. Players can't drop
  items in the last 15 seconds, and are frozen for the last 3 (title on screen; no moving, building, interacting,
  attacking or taking damage; commands still work). The interval can adapt to the entity or player count, and
  a performance gate can hold clears back until the server has been lagging (MSPT) for a set time.
  Cleared items are kept for a few minutes so staff can take them or give them back (`/lostitems`).
- **Chunk finder**: a menu of the laggiest chunks inside any online player's view distance, across every world,
  showing who is rendering each one (click to teleport). Staff are also alerted automatically when any loaded
  chunk goes over the alert threshold.

Based on the Entity Clearing and Chunk Finder modules of ClearLaggEnhanced, rebuilt in the Cyber style
(one small config, no GUI config files, all text in `Messages.java`).

## Commands

- `/clearlag` (alias `/lagg`): time until the next entity clear
- `/clearlag now`: clears entities straight away (doesn't reset the timer) and shows the top entity types cleared
- `/lostitems [player]`: items removed by clears, newest first, optionally only one player's drops. Each item shows
  who dropped it (and if it was a death drop), where and when. Left click takes it, right click gives it straight
  back to whoever dropped it (if they're online and have room)
- `/clearlag status`: next clear, active interval (and adaptive metric) and performance gate state
- `/lag` (alias `/performance`): TPS, MSPT, memory, loaded chunks/entities/players per world (hover a world for
  its top entity types) and the time until the next clear
- `/reboot [cancel]`: 60 second reboot countdown (live action bar, chat + bell at 60/30/15/10/5/3/2/1), then
  `Bukkit.restart()` (needs `restart-script` in spigot.yml). Moved from CyberSurvival
- `/maintenance <on|off|add|remove|list> [player]`: Cyber's own whitelist. While on, only staff
  (`cyber.maintenance.bypass`) or players in `maintenance.yml` can join; turning it on kicks everyone else. The
  state is saved in `maintenance.yml`, so it stays on across restarts. Players who never joined can be added (the
  name is looked up), and names typed into the file by hand also work (`players: [Name1, Name2]` is fine; the UUID
  is filled in when they join). No MOTD changes, since Velocity answers server list pings. Using vanilla `/whitelist`
  shows a message pointing to `/maintenance`; keep `white-list=false` in server.properties
- `/laggychunks` (alias `/chunkfinder`): menu of every chunk with at least `entity-threshold` entities inside
  any online player's view distance (all worlds), most entities first, 45 per page. Each grass block shows the
  world, centre, entity count, who is rendering it and the top entity types. Click one to teleport to a safe spot
  in its middle; the clock rescans
- `/serverutils reload` (alias `/csu`): reloads `config.yml` and restarts the clear timer

Permissions: `cyber.clearlag` (default: everyone), `cyber.clearlag.admin` (`now`/`status`, default: op),
`cyber.laggychunks` (default: op), `cyber.laggychunks.alerts` (receive lag alerts, default: op),
`cyber.lostitems` (default: op), `cyber.lag` (default: op), `cyber.restart` (`/reboot`, default: op),
`cyber.clearlag.bypass` (skip the drop lock and freeze, default: nobody), `cyber.maintenance` and
`cyber.maintenance.bypass` (default: op), `cyber.admin` (`/serverutils reload`).

Clicking a chunk in `/laggychunks` or a lag alert runs the server's normal `/tp` (yours, e.g. Essentials), so it
needs that tp permission. Coordinates only work in your own world: a menu chunk in another world tps you to a player rendering it.

## Configuration

- `config.yml`:
  - `modules`: turn entity clearing / the chunk finder on or off
  - `entity-clearing`: `interval`, `adaptive-interval`, `performance-gate`, `protect` toggles, `worlds`
    (empty = all), entity `whitelist`, `item-whitelist`, `chat-warnings` / `action-bar-warnings` (seconds before the clear), `countdown-from`, `sound`,
    `console`, `lost-items` (`keep-minutes`, `max-items`; memory only, gone on restart)
  - `chunk-finder`: `entity-threshold`; `alerts` (`threshold`, `check-seconds`,
    `cooldown-minutes` per chunk)
- `Messages.java`: all messages, colours and the warning sound.

Players are never cleared. Bred babies are tagged when they are born, so `protect.bred-mobs` only covers mobs
bred while the plugin is installed.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberServerUtils-1.0.jar`.

## Authors

SBPro, with Claude. Original modules from ClearLaggEnhanced.
