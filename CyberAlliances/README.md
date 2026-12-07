# CyberAlliances

CyberAlliances is a Paper 26.3 team plugin for the Cyber network. Players form alliances of up to 5, earn alliance XP
together and unlock permanent potion buffs as the alliance levels up.

## Features

- **Alliances**: create an alliance with a 3-24 character name (letters, numbers, spaces, `_` and `-`), invite up to
  4 other players, and use a private alliance chat. The owner invites, kicks and deletes; members can leave.
- **Alliance XP**: members earn XP for the whole alliance from mining, woodcutting, excavating, farming, fishing and
  slaying. Rarer things are worth more (for example Cod 3, Enchanted Book 10, Ghast 12). The XP values menu lists
  every source.
- **Levels 1-10**: XP needed in total: 500 (level 2), 1,250, 2,250, 3,500, 5,000, 6,750, 8,750, 11,000 and 14,000
  (level 10).
- **Buffs**: every online member gets permanent effects from the alliance's level:

  | Level | Buff |
  | --- | --- |
  | 2 | Health Boost I |
  | 4 | Speed I |
  | 5 | Haste I |
  | 6 | Strength I |
  | 10 | Health Boost II, Speed II, Strength II |

  Buffs are removed when you leave and re-applied when you join.
- **Menus**: `/alliance` opens your alliance's info (members, level and a progress bar), `/alliance level` shows the
  levels and buffs, and `/alliance top` ranks every alliance by XP (45 per page, with a button to jump to yours).
  Deleting asks for confirmation in a menu.
- **PlaceholderAPI** (optional): `%cyberalliances_name%`, `%cyberalliances_members%`, `%cyberalliances_members_max%`
  and `%cyberalliances_level%`.

## Setup

1. **Install.** Put `CyberAlliances-1.0.jar` in `plugins/` (with
   [PlaceholderAPI](https://modrinth.com/plugin/placeholderapi) if you want the placeholders) and restart the server.
2. **Done.** Everyone can use `/alliance`; there are no permissions.

## Permissions

None. Every command is available to everyone. Owner-only actions (invite, kick, delete) are checked by the plugin.

## Commands

- `/alliance` (alias `/a`): your alliance's info menu
- `/alliance create <name>`: create an alliance
- `/alliance info [alliance]`: info about your alliance or another one
- `/alliance invite <player>`: invite a player (owner)
- `/alliance accept <alliance>`: accept an invite
- `/alliance kick <player>`: remove a member (owner)
- `/alliance leave`: leave your alliance (the owner deletes it instead)
- `/alliance delete`: delete your alliance (owner, with a confirm menu)
- `/alliance chat`: toggle alliance chat (your messages only go to your alliance)
- `/alliance top`: the alliance leaderboard
- `/alliance level`: levels, buffs and XP values

## Configuration

There is no config file.

- `data.yml`: generated. Every alliance's name, owner, members, level and XP.
- `AllianceXpService.java`: XP values and the level thresholds.
- `AllianceBuffService.java`: the buffs per level.
- `Alliance.java`: `MAX_MEMBERS` (5).
- `Messages.java`: all text, menu items and colours.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberAlliances-1.0.jar`.

## Authors

SBPro, with Claude.
