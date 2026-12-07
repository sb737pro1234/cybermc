# CyberProfiles

CyberProfiles is a Paper 26.3 plugin for the Cyber network with player profiles, statistics and a friends system.
Choices are shown in dialogs and lists of players in inventories of heads.

## Features

- **Profiles**: `/profile [player]` opens a player's profile: their **Statistics** (online players only), their head
  with a short overview (rank, balance, playtime, first join...) and their **Friends**.
- **Statistics**: `/stats [player]` shows a player's vanilla statistics in seven categories: Combat (player kills,
  mob kills, deaths), Mining (blocks broken, tools broken), Building (blocks placed, items crafted), Exploration
  (distance travelled, jumps), Farming (crops harvested, animals bred), Fishing (fish caught) and General (playtime,
  times slept).
- **Friends**: `/friends` opens the friends dialog:
  - **Friends List**: your friends as heads. Click one for View Stats, View Profile, View Friends and Remove Friend
    (with a confirm).
  - **Add Friend**: online players as heads; click to send a request.
  - **Requests**: incoming requests; click to accept or deny.
  - **Settings**: three toggles, all on by default.
  - Lists show 45 heads per page with Previous, Back and Next buttons. Back buttons inside a profile always return to
    the profile.
- **Friend settings** (also in CyberSurvival's `/settings` -> Friends):
  - **Requests**: with this off, nobody can send you new requests. If you already sent someone a request, they can
    still accept it.
  - **Friend Notifications**: "Friend X joined / left / died" messages. Vanished staff are never announced.
  - **Friendly Fire**: with this off (for either friend), friends can't hurt each other with melee or projectiles. The
    attacker gets an action bar message. Potions and TNT aren't blocked.

## Setup

1. **Install.** Put `CyberProfiles-1.0.jar` in `plugins/` and restart the server. CyberSurvival's `/settings` Friends
   button only appears when CyberProfiles is installed.
2. **Done.** Everyone can use `/profile`, `/stats` and `/friends`.

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.profile` | `/profile` | everyone |
| `cyber.statistics` | `/statistics` | everyone |
| `cyber.friends` | `/friends` | everyone |

## Commands

- `/profile [player]`: open a profile
- `/statistics [player]` (alias `/stats`): open the statistics menu
- `/friends` (alias `/f`): the friends dialog
- `/friends add|accept|deny|remove <player>`: manage friends by name
- `/friends view <player>`: see someone's friends
- `/friends list`, `/friends requests`, `/friends settings`: open that part of the menu

## Configuration

There is no config file.

- `friends.yml`: generated. Every friendship (saved on both players). Pending requests are kept in memory.
- `friendsettings.yml`: generated. Players' friend settings that differ from the default.
- `Messages.java`: all text, menu items, colours and sounds.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberProfiles-1.0.jar`. CyberSurvival depends on this plugin, so run
`mvn install` here before building CyberSurvival.

## Authors

SBPro, with Claude.
