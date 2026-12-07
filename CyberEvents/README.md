# CyberEvents

CyberEvents is a Paper 26.3 plugin for CyberMC's server events. It will hold KOTH, chat games and more. The first
part built is the **warzone safe zone protector**, which stops combat-tagged players from hiding in the warzone's
safe zone.

## Features

- **Glass wall**: when a combat-tagged player (tagged by CyberCombat) comes within 5 blocks of the safe zone, a
  5 wide x 5 tall patch of red stained glass panes appears on the zone's edge in front of them. It follows them along
  the border and disappears when they walk off or their tag ends. Only the tagged player sees it, and nothing is
  placed in the world.
- **Bounce back**: walking, flying or swimming into the zone bounces them back off the wall, with a sound and a
  "can't enter while in combat" message (at most every 3 seconds).
- **Riding in**: horses, pigs, camels and so on, and boats or minecarts carrying a tagged player, bounce back too.
- **Teleporting in**: ender pearls, chorus fruit and command or plugin teleports (`/spawn`, `/home`, `/warp`...) that
  would land inside the zone are cancelled.
- **Pushed out**: a tagged player who is already inside (tagged from outside, logged in there...) is pushed towards
  the nearest edge every half a second. If they're still inside after 5 seconds, they're put on the ground just
  outside the nearest edge.
- **Full height**: the safe zone covers the whole world height, so you can't pillar over it or dig under it.

The safe zone's PvP protection itself still comes from CyberProtect. This plugin only keeps tagged players out.

## Setup

1. **Install.** Put `CyberEvents-1.0.jar` in `plugins/` next to CyberCombat. CyberCombat is optional, but without it
   nobody is ever in combat, so nothing is blocked.
2. **Set the safe zone.**
   1. Run `/event admin warzonewand` to get the Warzone Wand.
   2. Left-click a block for point 1 and right-click a block for point 2 (same world).
   3. As soon as both are set, that area becomes the safe zone and is saved to `plugins/CyberEvents/warzone.yml`.
   4. Holding the wand shows the current border with red particles.
3. **Match CyberProtect.** Make the CyberProtect PvP region cover the same area you selected here.
4. **Bypass (optional).** Nobody bypasses by default, not even ops. To let someone in while tagged:
   ```
   /lp user <player> permission set cyber.events.warzone.bypass true
   ```

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.events.admin` | `/event admin` and using the Warzone Wand | op |
| `cyber.events.warzone.bypass` | entering the safe zone while combat-tagged | nobody |

## Commands

- `/event admin warzonewand` (alias `/events`): gives you the Warzone Wand

## Configuration

- `warzone.yml`: the safe zone's world and corners (written by the wand).
- `Messages.java`: all text, colours and sounds.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberEvents-1.0.jar`. Works best with CyberCombat.

## Authors

SBPro, with Claude.
