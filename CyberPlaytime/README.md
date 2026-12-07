# CyberPlaytime

CyberPlaytime is a Paper 26.3 playtime plugin for the Cyber network: `/playtime`, a `/playtop` leaderboard and
one-time playtime milestone rewards.

Playtime is read from the vanilla `PLAY_ONE_MINUTE` statistic (total ticks played), so it already includes everything
players had before this plugin was added.

## Features

- **Playtime**: `/playtime [player]` shows your playtime or anyone else's, online or offline.
- **Leaderboard**: `/playtop` opens the top 45 players by playtime, with your own position in slot 49.
- **Milestone rewards**: one-time rewards for reaching a total playtime (1h, 3h, 6h, ... 30d). Each player can claim
  each milestone once. Players who already had playtime can claim the milestones they've passed.
- **Rewards menu**: lime dye (glowing) = claimable, gray dye = claimed, red dye = locked (with the time left and a
  progress bar). Click a claimable milestone to claim it. Slot 49 shows your playtime and how many rewards you've
  claimed.
- **Notifications**: a few seconds after joining, players are told how many rewards they can claim. While online,
  they get a message (with a clickable `/playtime rewards` link) and a sound each time a new milestone unlocks.
- **Safe claiming**: the claim is saved to `claimed.yml` before the reward commands run, so it can't be claimed twice.
- **PlaceholderAPI** (optional): `%cyberplaytime_formatted%` shows compact playtime, for example `5m`, `1h 10m` or
  `2d 5h`.

## Setup

1. **Install.** Put `CyberPlaytime-1.0.jar` in `plugins/` (with
   [PlaceholderAPI](https://modrinth.com/plugin/placeholderapi) if you want the placeholder) and restart the server.
2. **Set the milestones** in `Rewards.java` (see [Configuration](#configuration)) and rebuild if you want different
   rewards.
3. **Done.** Everyone can use `/playtime`, `/playtop` and the rewards menu.

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.playtop` | `/playtime` and `/playtop` | everyone |
| `cyber.playtime.rewards` | the rewards menu and claiming rewards | everyone |
| `cyber.playtime.admin` | `/playtime rewards reset` | op |
| `cyber.admin` | `/playtop reload` | op |

## Commands

- `/playtime [player]`: shows your playtime, or another player's
- `/playtop` (aliases `/playtimetop`, `/topplaytime`): the top 45 players
- `/playtop reload`: rebuilds the cached leaderboard
- `/playtime rewards` (or `/playtimerewards`, `/ptrewards`): opens the rewards menu
- `/playtime rewards reset <player> [milestone]`: makes a milestone (or all of them) claimable again

## Configuration

- `Rewards.java`: the milestones: ID, name, playtime needed, menu slot, reward lore and the console commands run on
  claim (`%player%` is the player's name). Changing a milestone's ID makes it claimable again for everyone.
- `Messages.java`: menu names, lore, colours, sounds, menu materials and messages.
- `claimed.yml`: generated. Which milestones each player has claimed.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberPlaytime-1.0.jar`.

## Authors

SBPro, with Claude.
