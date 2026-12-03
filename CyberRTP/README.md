# CyberRTP

CyberRTP is a Paper 26.3 random teleport plugin for the Cyber network. Players pick the overworld, nether or end
from a menu, wait out a short countdown (moving cancels it) and are teleported to a safe random spot inside that
dimension's area. The safe-location search runs during the countdown, so the teleport is usually instant at 0.

Based on a random teleport plugin by Duuchniuk, rebuilt in the Cyber style. The area searching code is unchanged.

## Commands

- `/rtp` (alias `/wild`): opens the random teleport menu
- `/rtp <overworld|nether|end>`: starts the countdown for that dimension straight away, without the menu
- `/rtp admin`: opens the settings menu. One row per dimension: click a bound (min/max X, Z, Y)
  and type the new value in chat (`cancel` to stop), or click the dye to enable/disable that dimension. Changes save
  to `config.yml` straight away.

Permissions: `cyber.rtp` (`/rtp`, default: everyone), `cyber.rtp.admin` (`/rtp admin`, default: op)

## Configuration

- `config.yml`: per dimension `enabled`, `world` and the X/Z/Y bounds; `teleport.countdown-seconds`,
  `teleport.move-cancel-distance` (blocks) and `teleport.max-location-attempts`. If the configured world isn't
  loaded, the first loaded world of that dimension type is used.
- `Messages.java`: menu names, lore, colours, sounds and messages.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberRTP-1.0.jar`.

## Authors

SBPro, with Claude. Original plugin by Duuchniuk.
