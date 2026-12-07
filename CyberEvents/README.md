# CyberEvents

CyberEvents is a Paper 26.3 plugin for CyberMC's server events. It will hold KOTH, chat games and more. The first
part built is the **warzone safe zone protector**.

## Warzone safe zone protector

The warzone's safe zone stops PvP (that's still done by CyberProtect). This plugin stops **combat-tagged** players
(tagged by CyberCombat) from getting into it.

- **Glass wall**: when a tagged player comes within 5 blocks of the safe zone, a 5 wide x 5 tall patch of red stained
  glass panes appears on the zone's edge in front of them. It follows them as they move along the border, and goes
  away when they walk off or their tag ends. Only the tagged player sees it, and nothing is placed in the world.
- **Bounce back**: walking, flying or swimming into the zone bounces them back off the wall, with a sound and a
  "can't enter while in combat" message (at most every 3 seconds).
- **Riding in**: horses, pigs, camels etc. and boats/minecarts carrying a tagged player bounce back too.
- **Teleporting in**: ender pearls, chorus fruit and command/plugin teleports (`/spawn`, `/home`, `/warp`...) that
  would land inside the zone are cancelled.
- **Pushed out**: a player who is inside the zone while tagged (tagged from outside, logged in there...) gets
  pushed towards the nearest edge every half a second. If they're still inside after 5 seconds, they're put on
  the ground just outside the nearest edge.
- The safe zone covers the **full world height**, so you can't pillar over it or dig under it.

### Setting the safe zone

1. `/event admin warzonewand` gives you the Warzone Wand.
2. Left click a block for point 1, right click a block for point 2 (same world).
3. As soon as both are set, that area becomes the safe zone and is saved to `plugins/CyberEvents/warzone.yml`.
4. Holding the wand shows the current border with red particles.

Make the CyberProtect PvP region match the area you select here.

## Commands

| Command | Description | Permission |
| --- | --- | --- |
| `/event admin warzonewand` | Gives you the Warzone Wand | `cyber.events.admin` |

Alias: `/events`.

## Permissions

| Permission | Description | Default |
| --- | --- | --- |
| `cyber.events.admin` | `/event admin` commands and using the wand | op |
| `cyber.events.warzone.bypass` | Enter the safe zone while combat-tagged | false |

## Requirements

- Paper 26.3, Java 25
- CyberCombat (optional, but without it nobody is ever in combat, so nothing is blocked)

## Authors

- SBPro
- Claude (Anthropic)
