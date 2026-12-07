# CyberWarp

CyberWarp is a Paper 26.3 plugin that adds the survival server's three fixed warps: spawn, the warzone and the
crates. Players get a short countdown before teleporting, and staff set each warp where they're standing.

## Features

- **Three warps**: `/spawn` (alias `/lobby`), `/warzone` (alias `/pvp`) and `/crates`.
- **Countdown teleport**: a 5 second countdown in the action bar. Moving to another block cancels it; looking around
  doesn't. Starting another warp replaces the running countdown.
- **Set in-game**: `/setspawn`, `/setwarzone` and `/setcrates` save your exact position and facing direction.

## Setup

1. **Install.** Put `CyberWarp-1.0.jar` in `plugins/` and start the server once to create
   `plugins/CyberWarp/config.yml`.
2. **Set the warps.** Stand at each spot and run `/setspawn`, `/setwarzone` and `/setcrates`. This needs
   `cyber.admin` (op by default).
3. **Done.** Everyone can use `/spawn`, `/warzone` and `/crates` without any permission.

## Permissions

| Permission | Allows |
| --- | --- |
| `cyber.admin` | `/setspawn`, `/setwarzone`, `/setcrates` (op by default) |

`/spawn`, `/warzone` and `/crates` need no permission.

## Commands

- `/spawn` (alias `/lobby`): teleport to spawn after the countdown
- `/warzone` (alias `/pvp`): teleport to the warzone after the countdown
- `/crates`: teleport to the crates after the countdown
- `/setspawn`, `/setwarzone`, `/setcrates`: save your location as that warp

## Configuration

- `config.yml`: the `spawn`, `warzone` and `crates` locations. They're written by the set commands, so you don't
  normally edit this by hand.
- `WarpHelper.java`: `COUNTDOWN_SECONDS` (5).
- `Messages.java`: all text and colours.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberWarp-1.0.jar`.

## Authors

SBPro, with Claude.
