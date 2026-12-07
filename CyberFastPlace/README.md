# CyberFastPlace

CyberFastPlace is a Paper 26.3 plugin that lets players place a whole line of blocks with one click. It also works
for planting crops and saplings.

## Features

- **Line placing**: with fastplace on, right-clicking a block places a line of the held block out from the clicked
  face, up to the amount you chose.
- **Crops and saplings**: clicking farmland with seeds plants a line of crops in the direction you clicked.
  Saplings are planted in a line too, as long as the ground lets them grow.
- **Safe stops**: the line stops at world height, the world border, a block that can't be replaced, or ground a crop
  or sapling can't grow on. Only the blocks actually placed are taken from your inventory, and it never places more
  than you carry.
- **Rank tiers**: each tier permission allows a bigger line (16, 32, 64 or 128 blocks).
- Not saved: fastplace turns off when you leave or the server restarts.

## Setup

1. **Install.** Put `CyberFastPlace-1.0.jar` in `plugins/` and restart the server.
2. **Give permissions.** Everything is op-only by default. Give each rank `cyber.fastplace.use` and its tier:
   ```
   /lp group <rank> permission set cyber.fastplace.use true
   /lp group <rank> permission set cyber.fastplace.use.32 true
   ```
   Plain `cyber.fastplace.use` allows lines of up to 16 blocks.
3. **Use it.** Run `/fp 16`, hold a stack of blocks and right-click a block. Run `/fp` again to turn it off.

## Permissions

All default to **op**.

| Permission | Allows |
| --- | --- |
| `cyber.fastplace.use` | `/fp`, lines of up to 16 blocks |
| `cyber.fastplace.use.16` | lines of up to 16 blocks |
| `cyber.fastplace.use.32` | lines of up to 32 blocks |
| `cyber.fastplace.use.64` | lines of up to 64 blocks |
| `cyber.fastplace.use.128` | lines of up to 128 blocks |

## Commands

- `/fp <amount>` (alias `/fastplace`): turn fastplace on, placing up to `<amount>` blocks per click (up to your tier)
- `/fp`: turn fastplace off

## Configuration

There are no settings in `config.yml`. All text is in `Messages.java`.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberFastPlace-1.0.jar`.

## Authors

SBPro, with Claude. Contributions by CrazyLadAlexx.
