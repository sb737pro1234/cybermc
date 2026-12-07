# CyberTeleport

CyberTeleport is a Paper 26.3 teleport plugin for the Cyber network: player teleport requests (`/tpa`, `/tpahere`)
with countdowns and toggles, and staff teleports (`/tp`, `/tphere`, `/tpall`, `/spectate`) with a confirm menu.

## Features

- **Teleport requests**: `/tpa <player>` asks to teleport to someone, and `/tpahere <player>` asks them to teleport to
  you. They accept with `/tpaccept` or deny with `/tpdeny`. Requests expire after 3 minutes, and `/tpacancel` cancels
  your own.
- **Countdown**: request teleports have a 5 second countdown. Moving cancels it. Ranks can get a shorter countdown
  with `cyber.teleport.time.<seconds>` (the lowest one they have counts, `0` = instant).
- **Toggles** (saved across restarts):
  - `/tpatoggle` (alias `/tptoggle`): block requests asking you to teleport to someone (`/tpahere`)
  - `/tpaheretoggle`: block requests asking to teleport to you (`/tpa`)
  - `/tpauto`: accept every `/tpa` request automatically (`/tpahere` is never accepted automatically)
- **Staff teleports**: `/tp`, `/tp2p`, `/tphere` and `/tpall` open a confirm menu (cancel | action | confirm) before
  anyone is moved, so a typo can't teleport the wrong person. `/tp` also takes coordinates.
- **Spectate**: `/spectate <player>` puts you in spectator mode at that player. `/spectate` on its own puts you back
  in the game mode you had before.
- **`/tpall` bypass**: players with `cyber.teleport.tpall.bypass` aren't pulled by `/tpall`.

## Setup

1. **Install.** Put `CyberTeleport-1.0.jar` in `plugins/` and restart the server.
2. **Done for players.** Everyone can use the request commands and toggles.
3. **Give staff permissions:**
   ```
   /lp group <staff> permission set cyber.teleport.tp true
   /lp group <staff> permission set cyber.teleport.tphere true
   /lp group <staff> permission set cyber.teleport.spectate true
   /lp group <admin> permission set cyber.teleport true
   ```
4. **Faster teleports (optional).** Give ranks a shorter countdown:
   ```
   /lp group <rank> permission set cyber.teleport.time.3 true
   ```

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.teleport.tpa` | `/tpa` | everyone |
| `cyber.teleport.tpahere` | `/tpahere` | everyone |
| `cyber.teleport.tpaccept` | `/tpaccept` | everyone |
| `cyber.teleport.tpdeny` | `/tpdeny` | everyone |
| `cyber.teleport.tpacancel` | `/tpacancel` | everyone |
| `cyber.teleport.tptoggle` | `/tpatoggle` | everyone |
| `cyber.teleport.tpaheretoggle` | `/tpaheretoggle` | everyone |
| `cyber.teleport.tpauto` | `/tpauto` | everyone |
| `cyber.teleport.time.<seconds>` | a shorter request countdown (0-300, lowest counts) | nobody |
| `cyber.teleport.tp` | `/tp <player>` and `/tp2p` | op |
| `cyber.teleport.tp.coordinates` | `/tp <x> <y> <z>` | op |
| `cyber.teleport.tp.others` | `/tp <player> <player>` | op |
| `cyber.teleport.tphere` | `/tphere` | op |
| `cyber.teleport.tpall` | `/tpall` | op |
| `cyber.teleport.tpall.bypass` | not being pulled by `/tpall` | nobody |
| `cyber.teleport.spectate` | `/spectate` | op |
| `cyber.teleport` | all of the above except the bypass and time permissions | op |

## Commands

- `/tpa <player>`: ask to teleport to a player
- `/tpahere <player>`: ask a player to teleport to you
- `/tpaccept [player]`: accept the newest request, or the one from that player
- `/tpdeny`: deny the newest request
- `/tpacancel`: cancel your outgoing requests
- `/tpatoggle` (alias `/tptoggle`), `/tpaheretoggle`, `/tpauto`: the toggles
- `/tp <player>`: teleport to a player
- `/tp <player> <player>`: teleport one player to another
- `/tp <x> <y> <z>`: teleport to coordinates
- `/tp2p <player>`: teleport yourself to a player
- `/tphere <player>`: teleport a player to you
- `/tpall`: teleport everyone to you
- `/spectate [player]`: spectate a player, or stop spectating

## Configuration

There is no config file.

- `preferences.yml`: generated. Each player's toggles.
- `TeleportTimeResolver.java`: `DEFAULT_TIME`, the countdown (5 seconds).
- `TeleportRequestManager.java`: `REQUEST_EXPIRATION_MILLIS`, how long requests last (3 minutes).
- `Messages.java`: all text, colours and sounds.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberTeleport-1.0.jar`.

## Authors

SBPro, with Claude.
