# CyberSurvival

CyberSurvival is the Paper 26.3 plugin for the Cyber network's survival server. It runs the tab list, nametags and
scoreboard, the `/settings` menu, the bigger ender chest, `/ranks` with Rank Notes, `/baltop`, forced gamerules and
a few small survival features.

## Features

- **Tab list** (replaces the TAB plugin): a header and footer, players sorted by rank, and a 60 slot / 3 column layout
  with staff in the first column. Names use LuckPerms prefixes and suffixes, and the Player group gets its own
  `[Player]` style. Nametags above heads match. Spectators never look like spectators in tab. "... and X more" shows
  when the layout is full.
- **Scoreboard**: a sidebar with your balance, alliance, coins, mastery, playtime, kills, deaths, online count and
  ping (uses PlaceholderAPI). Players can turn it off in `/settings`.
- **Settings menu**: `/settings` has sections for:
  - **General**: chat visibility, trade requests (CyberEconomy), entity clear messages and action bar
    (CyberServerUtils), reboot messages
  - **Visuals**: scoreboard, bossbar, join title, night vision, glow
  - **Teleport**: TPA, TPAHere and TPAuto (CyberTeleport)
  - **Friends**: requests, notifications and friendly fire (only when CyberProfiles is installed)
  - **Misc**: chat colour, crafting table, ender chest

  Settings are saved per player.
- **Ender chest**: `/enderchest` opens a bigger ender chest: 3 rows for everyone, and 4, 5 or 6 rows by rank (Lord 4,
  King 5, Cyber 6). Rows 1-3 are the vanilla ender chest, so placed ender chests show the same items. Items in rows
  you lose access to are kept hidden, never deleted. Staff can open other online players' ender chests.
- **Ranks**: `/ranks` shows every rank and its perks. `/ranks give <player> <rank>` gives a tradeable Rank Note.
  Clicking it opens a confirm menu; confirming adds that LuckPerms group permanently (other groups are kept). It's
  refused if the player already has that rank or higher. Every note has a unique ID, so copies only work once.
- **Baltop**: `/baltop` shows the richest players in a menu.
- **Gamerules**: the gamerules in `config.yml` (default `pvp` and `keep_inventory` on) are forced in every world on
  startup, on reload and when a world loads. Using `/gamerule` reminds you to change the config instead.
- **Auto Smelt**: `/customenchant give <player> autosmelt` adds Auto Smelt to the pickaxe the player is holding, so ores
  drop smelted.
- **Small extras**: `/hub` sends you to the hub, `/hideplayer` hides everyone else, `/glow` makes you glow, and joins
  are held back for 15 seconds after startup so players don't join a half-loaded server.

## Setup

1. **Install.** Put `CyberSurvival-1.0.jar` in `plugins/` with LuckPerms and
   [PlaceholderAPI](https://modrinth.com/plugin/placeholderapi). CyberEconomy, CyberProfiles, CyberServerUtils and
   CyberTeleport add their sections to `/settings`. Remove the TAB and EnderVault plugins if you still have them.
   Start the server once to create `config.yml` and `tab.yml`.
2. **Edit the tab list and scoreboard** in `tab.yml` (see [Configuration](#configuration)) and run
   `/cybersurvival reload`.
3. **Check the gamerules** in `config.yml`.
4. **Give permissions.** Players already have `/settings`, `/ranks`, `/baltop`, `/hub` and the chat/bossbar toggles.
   For example:
   ```
   /lp group <rank> permission set cyber.enderchest true
   /lp group lord permission set cyber.enderchest.rows.4 true
   /lp group king permission set cyber.enderchest.rows.5 true
   /lp group cyber permission set cyber.enderchest.rows.6 true
   /lp group <rank> permission set cyber.glow true
   /lp group <staff> permission set cyber.enderchest.others true
   ```
   Rank Notes use the LuckPerms groups `rank-2` (Jester) to `rank-8` (Cyber).

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.settings` | `/settings` | everyone |
| `cyber.chattoggle` | `/chattoggle` | everyone |
| `cyber.bossbar` | `/bossbartoggle` | everyone |
| `cyber.baltop` | `/baltop` | everyone |
| `cyber.hub` | `/hub` | everyone |
| `cyber.enderchest` | `/enderchest` | op |
| `cyber.enderchest.others` | opening other players' ender chests | op |
| `cyber.enderchest.rows.4` / `.5` / `.6` | a 4, 5 or 6 row ender chest | `.6` op, others nobody |
| `cyber.hideplayer` | `/hideplayer` | nobody |
| `cyber.glow` | `/glow` | nobody |
| `cyber.ranks.give` | `/ranks give` | op |
| `cyber.admin` | `/cybersurvival reload`, `/customenchant`, `/baltop reload` | op |

## Commands

- `/settings`: the settings menu
- `/enderchest [player]` (aliases `/ec`, `/echest`): your ender chest, or another player's
- `/ranks` (aliases `/perks`, `/permissions`): the ranks menu
- `/ranks give <player> <rank>`: give a Rank Note (`jester`, `squire`, `bishop`, `knight`, `lord`, `king`, `cyber`)
- `/baltop` (aliases `/balancetop`, `/topbalance`): the richest players. `/baltop reload` refreshes it.
- `/hub` (alias `/lobby`): go to the hub
- `/chattoggle` (alias `/togglechat`), `/bossbartoggle` (alias `/togglebossbar`)
- `/hideplayer` (alias `/hp`), `/glow`
- `/customenchant give <player> autosmelt`: add Auto Smelt to their held pickaxe
- `/cybersurvival reload` (alias `/survival`): reload `config.yml` and `tab.yml`

## Configuration

- `config.yml`: `gamerules.enabled`, `gamerules.disabled-worlds` and `gamerules.rules` (any gamerule, true/false or
  a number). Turning it off stops forcing them but doesn't change them back.
- `tab.yml`
  - `tab.header` / `tab.footer`: lines of text (`&`, `&#RRGGBB`, `<#RRGGBB>` and MiniMessage, with placeholders)
  - `tab.sort-by`: what players are sorted by (default the LuckPerms group weight)
  - `tab.layout`: `enabled`, and `groups` with a `permission` and the `slots` they fill (default staff 1-20, players
    21-60)
  - `scoreboard.enabled`, `scoreboard.title`, `scoreboard.lines`
- `Ranks.java`: the ranks, their LuckPerms groups and prefixes.
- `TabNames.java`: how names look in tab and above heads.
- `Messages.java` and `SettingsMessages.java`: all text, menu items, colours and sounds.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberSurvival-1.0.jar`. Run `mvn install` in CyberEconomy and
CyberProfiles first. The tab code uses the test server's Paper jar (the `nms.server` property in `pom.xml`), so update
those paths after a Minecraft update.

## Authors

SBPro, with Claude.
