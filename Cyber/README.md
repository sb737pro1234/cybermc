# Cyber

Cyber is the Cyber network's core Paper 26.3 plugin. It has the everyday commands (messages, gamemodes, heal, feed,
virtual crafting stations, trash, rules) and the server's join, leave and death messages.

## Features

- **Private messages**: `/msg` and `/r`. Replies work from either side of the conversation. `/msgtoggle` stops you
  receiving private messages.
- **Join, leave and death messages**: new players get a server-wide welcome. Returning players only get a join/leave
  message if they have `cyber.announcejoinleave` (for example staff or ranks). Death messages are only shown for
  player kills.
- **Confirm menus**: `/kill`, `/heal`, `/feed`, `/clear` and gamemode changes open a confirm menu first, so they can't
  be run on the wrong player by mistake.
- **Virtual stations**: `/craft`, `/anvil`, `/smithing`, `/stonecutter`, `/loom`, `/cartography` and `/grindstone`
  open the station anywhere.
- **Trash**: `/trash` opens a menu to drop items into. Closing it asks you to confirm before the items are deleted.
- **Rules**: `/rules` opens a menu with the Discord, Chat and Game rules.
- **Colours**: renaming items in an anvil supports `&` colour codes and `&#RRGGBB` hex colours. `/colors` lists every
  colour and formatting code.
- **Staff tools**: `/say` sends a title and chat announcement to everyone, `/rename` renames the held item,
  `/onlinestaff` lists online staff, and `/nightvision` toggles night vision.
- **Links**: `/discord` and `/youtube` show the server's links.

## Setup

1. **Install.** Put `Cyber-1.0.jar` in `plugins/` and restart the server.
2. **Give permissions.** Players can already use `/msg`, `/r`, `/kill` (on themselves), `/ping`, `/trash`, `/rules`,
   `/colors`, `/discord`, `/youtube` and `/onlinestaff`. Everything else is op-only. For example:
   ```
   /lp group <rank> permission set cyber.gui.craft true
   /lp group <rank> permission set cyber.nightvision.self true
   /lp group <staff> permission set cyber.staff true
   /lp group <staff> permission set cyber.announcejoinleave true
   /lp group <staff> permission set cyber.gamemode true
   /lp group <staff> permission set cyber.gamemode.creative true
   ```
   Players with `cyber.staff` are listed in `/onlinestaff`.

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.kill.self` | `/kill` on yourself | everyone |
| `cyber.kill.others` | `/kill <player>` | op |
| `cyber.heal.self` + `cyber.heal` | `/heal` | op |
| `cyber.heal.others` | `/heal <player>` | op |
| `cyber.feed.self` + `cyber.feed` | `/feed` | op |
| `cyber.feed.others` | `/feed <player>` | op |
| `cyber.clear.self` | `/clear` | op |
| `cyber.clear.others` | `/clear <player>` | op |
| `cyber.gamemode` | `/gamemode` | op |
| `cyber.gamemode.creative` / `.survival` / `.adventure` / `.spectator` | that gamemode (and `/gmc`, `/gms`, `/gma`, `/gmsp`) | op |
| `cyber.gamemode.others` | changing another player's gamemode | op |
| `cyber.nightvision.self` | `/nightvision` | op |
| `cyber.nightvision.others` | `/nightvision <player>` | op |
| `cyber.gui.craft` / `.anvil` / `.smithing` / `.stonecutter` / `.loom` / `.cartography` / `.grindstone` | that virtual station | op |
| `cyber.gui.*` | every virtual station | op |
| `cyber.ping` | `/ping` | everyone |
| `cyber.ping.others` | `/ping <player>` | everyone |
| `cyber.trash` | `/trash` | everyone |
| `cyber.rename` | `/rename` | op |
| `cyber.say` | `/say` | op |
| `cyber.staff` | being listed in `/onlinestaff` | op |
| `cyber.announcejoinleave` | a join/leave message when you join or leave | op |

## Commands

- `/msg <player> <message>` (aliases `/message`, `/tell`, `/w`, `/whisper`), `/r <message>` (alias `/reply`)
- `/msgtoggle [on|off]`: turn incoming private messages on or off
- `/kill [player]` (alias `/suicide`), `/heal [player]`, `/feed [player]`, `/clear [player]`
- `/gamemode <mode> [player]` (alias `/gm`), `/gmc`, `/gms`, `/gma`, `/gmsp` `[player]`
- `/nightvision [player]` (alias `/nv`)
- `/craft` (aliases `/craftingtable`, `/workbench`), `/anvil`, `/smithing` (alias `/smithingtable`), `/stonecutter`,
  `/loom`, `/cartography` (alias `/cartographytable`), `/grindstone` (alias `/unenchant`)
- `/trash` (aliases `/bin`, `/disposal`)
- `/rename <name>`: rename the item in your hand (`&` and `&#RRGGBB` colours)
- `/say <message>` (aliases `/shout`, `/talk`): title and chat announcement
- `/ping [player]`, `/onlinestaff`, `/rules`, `/colors` (alias `/colours`)
- `/discord` (aliases `/dc`, `/apply`, `/bugs`), `/youtube`

## Configuration

There is no config file.

- `RulesCategory.java`: the rules in each `/rules` category.
- `Messages.java`: all text, colours, links, rules colours and the join/leave/death messages.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/Cyber-1.0.jar`.

## Authors

SBPro, with Claude.
