# CyberRTP

CyberRTP is a Paper 26.3 random teleport plugin for the Cyber network. Players pick the overworld, nether or end from
a menu, wait out a short countdown and are teleported to a safe random spot inside that dimension's area.

Based on a random teleport plugin by Duuchniuk, rebuilt in the Cyber style. The area searching code is unchanged.

## Features

- **Dimension menu**: `/rtp` opens a menu with the overworld, nether and end.
- **Countdown**: 5 seconds by default. Moving more than 2 blocks cancels it.
- **Fast teleports**: the safe-spot search runs during the countdown, so the teleport is usually instant at 0.
- **Safe spots**: always a safe place to stand, inside the dimension's X/Z/Y area.
- **Settings menu**: `/rtp admin` lets staff change every area bound and turn dimensions on or off in-game. Changes
  save to `config.yml` straight away.

## Setup

1. **Install.** Put `CyberRTP-1.0.jar` in `plugins/` and start the server once to create
   `plugins/CyberRTP/config.yml`.
2. **Check the worlds and areas.** The defaults are `world`, `world_nether` and `world_the_end`, with ±50,000 blocks
   in the overworld and end and ±15,620 in the nether. Change them in `config.yml` or with `/rtp admin`. If a
   configured world isn't loaded, the first loaded world of that dimension type is used.
3. **Done.** Everyone can use `/rtp`. Staff need `cyber.rtp.admin` (op by default) for the settings menu.

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.rtp` | `/rtp` and the menu | everyone |
| `cyber.rtp.admin` | `/rtp admin` (edit areas, turn dimensions on and off) | op |

## Commands

- `/rtp` (alias `/wild`): opens the random teleport menu
- `/rtp <overworld|nether|end>`: starts the countdown for that dimension straight away, without the menu
- `/rtp admin`: opens the settings menu. One row per dimension: click a bound (min/max X, Z, Y) and type the new
  value in chat (`cancel` to stop), or click the dye to enable or disable that dimension.

## Configuration

- `config.yml`
  - `dimensions.<overworld|nether|end>`: `enabled`, `world`, and the `min-x`/`max-x`, `min-z`/`max-z`, `min-y`/`max-y`
    bounds
  - `teleport.countdown-seconds` (5), `teleport.move-cancel-distance` (2 blocks),
    `teleport.max-location-attempts` (80 tries to find a safe spot)
- `Messages.java`: menu names, lore, colours, sounds and messages.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberRTP-1.0.jar`.

## Authors

SBPro, with Claude. Original plugin by Duuchniuk.
