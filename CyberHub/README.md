# CyberHub

CyberHub is a Paper 26.3 plugin for the Cyber network's hub (lobby) server. It gives players the hub items, protects
the hub, and adds double jump and launchpads.

## Features

- **Hub items** (given on every join and respawn, and locked in the inventory so they can't be moved or dropped):
  - **Server Selector** (compass, slot 1): opens a menu to switch servers through the Velocity proxy. Clicking Hub
    tells you you're already here.
  - **Ender Bow** (slot 5): hold to draw and release to fire an ender pearl, no arrows needed. You land where it hits.
    3 second cooldown.
  - **Player Visibility** (dye, slot 9): right-click to hide or show other players. Saved across restarts. 3 second
    cooldown.
- **Join**: players spawn at the hub spawn in `NewHub` with a clean inventory, and join, quit, death and advancement
  messages are hidden.
- **Bossbar and tab list**: a permanent bossbar ("Use the compass to switch servers!") and a tab header and footer with
  the online count and your ping.
- **Double jump**: tap jump twice to launch up and forwards, with a sound and cloud particles. No fall damage from it.
  Staff in CyberStaff's staff mode keep normal flight.
- **Launchpads**: walking onto a launchpad block sends you up to the pad's peak, fast at first and slowing to a stop,
  then you glide gently down to its landing spot.
  - You can't move sideways during the flight (you can still look around), and double jump, the Ender Bow and other
    items are blocked. No fall damage.
  - A breeze wind burst plays at take-off, a soft whoosh at the peak and a breeze landing sound at the end, with a
    cloud trail on the way.
  - Any number of named pads, each with its own blocks, peak and landing, saved in `launchpads.yml`.
  - **Launchpad Wand**: left-click a block to add it to the pad, right-click to remove it. While you hold it, that
    pad's blocks glow (only you see the glow) and the peak (blue) and landing (green) are marked with particles.
- **Hub protection**: players without `cyber.builder` can't break or place blocks, use buckets, hang or break item
  frames and paintings, open doors or trapdoors, interact with entities, use spawn eggs, eat, or throw wind charges.
  They take no fall, fire, lava, drowning, suffocation or void damage, and PvP is off. Builders get normal vanilla
  behaviour.
- **World rules** (for everyone): no explosions, no natural mob spawns (mobs in newly generated chunks are removed too),
  no fire spread and always clear weather.

## Setup

1. **Install.** Put `CyberHub-1.0.jar` in the hub server's `plugins/` and restart it. The hub world must be called
   `NewHub` (spawn is at `0.5, 1, 0.5`).
2. **Velocity.** The server selector uses the BungeeCord plugin channel, so keep `bungee-plugin-message-channel = true`
   in `velocity.toml` (the default). The server names in the menu must match `velocity.toml`.
3. **Builders.** Give builders `cyber.builder` so they can build and edit launchpads:
   ```
   /lp group <builder> permission set cyber.builder true
   ```
4. **Make a launchpad.**
   1. `/cyberhub launchpad wand main` creates a pad called `main` and gives you its wand.
   2. Left-click the blocks players should walk onto.
   3. Stand where the top of the flight should be and run `/cyberhub launchpad peak main`.
   4. Stand where players should land and run `/cyberhub launchpad landing main`.

   A pad only works once it has both a peak and a landing. `/cyberhub launchpad list` shows what each pad still
   needs. If the old command-block levitation elevator is still in the map, remove those command blocks.

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.survival` | `/survival` | everyone |
| `cyber.builder` | bypassing hub protection, `/cyberhub` and the Launchpad Wand | op |

## Commands

- `/survival` (alias `/smp`): sends you to the survival server
- `/cyberhub launchpad wand <pad>`: get the wand for a pad (creates the pad if it's new)
- `/cyberhub launchpad peak <pad>`: set the pad's peak to where you're standing
- `/cyberhub launchpad landing <pad>`: set the pad's landing to where you're standing
- `/cyberhub launchpad delete <pad>`: delete a pad
- `/cyberhub launchpad list`: every pad, its block count and whether it's ready

Pad names are letters, numbers, `-` and `_` (up to 32).

## Configuration

There is no config file.

- `launchpads.yml`: generated. Each pad's world, blocks, peak and landing.
- `visibility.yml`: generated. Players who have other players hidden.
- `LaunchpadManager.java`: launch speeds (`ASCENT_SPEED`, `GLIDE_HORIZONTAL_SPEED`, `GLIDE_VERTICAL_SPEED`) and the
  relaunch cooldown.
- `DoubleJumpListener.java`: double jump strength (`UP_SPEED`, `FORWARD_SPEED`).
- `CyberHub.java`: the hub world name and spawn.
- `Messages.java`: all text, item names, colours and the bossbar.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberHub-1.0.jar`.

## Authors

SBPro, with Claude.
