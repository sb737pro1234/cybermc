# CyberKits

CyberKits is a Paper 26.3 rank kit plugin for the Cyber network. Each rank has a kit with its own cooldown. Claiming
gives a tradeable Kit Note that turns into the kit's items when it's opened.

## Features

- **Eight rank kits**:

  | Kit | Permission | Cooldown | Menu slot |
  | --- | --- | --- | --- |
  | Starter (Member) | `cyber.kits.starter` (everyone) | 12h | 10 |
  | Jester | `cyber.kits.jester` | 24h | 12 |
  | Squire | `cyber.kits.squire` | 48h | 14 |
  | Bishop | `cyber.kits.bishop` | 72h | 16 |
  | Knight | `cyber.kits.knight` | 96h | 28 |
  | Lord | `cyber.kits.lord` | 120h | 30 |
  | King | `cyber.kits.king` | 144h | 32 |
  | Cyber | `cyber.kits.cyber` | 168h | 34 |

  Kits are named with the rank prefix (gradient) followed by " Kit" in the prefix's last hex colour.
- **Kits menu**: `/kits` shows each kit as a minecart. A **chest minecart** is claimable (left-click to claim), a
  plain **minecart** is claimed (the lore counts down the time left live), and a **furnace minecart** is locked (the
  lore names the rank needed). Right-click any kit to preview its items (read-only, with a Back button).
- **First join**: new players get the Starter kit's items straight into their inventory (no note), and every kit is
  locked. Starter, Jester and Squire stay locked for their normal cooldown. Bishop and above have a 2-day first-join
  lock instead (`FIRST_JOIN_LOCK` in `Kits.java`), so new players can claim them 2 days after joining. The kit lore
  explains this to players.
- **Kit Notes**: claiming gives a Kit Note (paper) instead of the items. Right-click it to get the kit. Notes can be
  traded or given away, and anyone holding one can open it.
  - Each note has a unique ID, and used IDs are saved to `kitnotes.yml` before the items are given, so duplicated
    copies only work once (the same as CyberCoins bank notes).
  - Claiming needs one free slot. Opening needs room for all the items, otherwise the note isn't used up.
  - A note gives the kit's items as they are when it's opened, not when it was claimed.
  - Kit Notes can't be used in crafting.
- **In-game editor**: set each kit's items by placing them in a menu.

## Setup

1. **Install.** Put `CyberKits-1.0.jar` in `plugins/` and restart the server.
2. **Fill the kits.** Run `/kits editor`, pick a kit, place its items and close the menu to save them to
   `kititems.yml`. A kit with no items can't be claimed.
3. **Give permissions.** Starter is for everyone. Give each rank its kit:
   ```
   /lp group jester permission set cyber.kits.jester true
   /lp group squire permission set cyber.kits.squire true
   /lp group bishop permission set cyber.kits.bishop true
   /lp group knight permission set cyber.kits.knight true
   /lp group lord permission set cyber.kits.lord true
   /lp group king permission set cyber.kits.king true
   /lp group cyber permission set cyber.kits.cyber true
   ```
   Each kit only checks its own permission. To let higher ranks claim lower kits too, use LuckPerms group
   inheritance.

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.kits.starter` | claiming the Starter kit | everyone |
| `cyber.kits.<kit>` | claiming that rank's kit (`jester`, `squire`, `bishop`, `knight`, `lord`, `king`, `cyber`) | op |
| `cyber.kits.admin` | `/kits editor`, `reload`, `give` and `cooldown` | op |

## Commands

- `/kits` (alias `/kit`): opens the kits menu
- `/kits editor [kit]`: pick a kit (or go straight to one), place the items, then close the menu to save
- `/kits reload`: re-reads `kititems.yml` and `cooldowns.yml`
- `/kits give <player> <rank>` (works from console): gives an online player that rank's Kit Note. Ignores their rank
  and cooldown and doesn't start a cooldown. Refused if they have no free slot or the kit has no items.
- `/kits cooldown reset <player> [kit]`: clears the cooldown (all kits if no kit is given)
- `/kits cooldown lock <player> [kit]`: restarts a full cooldown (all kits if no kit is given)

## Configuration

- `Kits.java`: kit IDs, names, rank prefixes (`&#RRGGBB` / `&` codes), menu slots, cooldowns, menu size and the
  first-join kit. If you add or rename a kit, add its `cyber.kits.<id>` permission to `plugin.yml`.
- `Messages.java`: menu names, lore, colours, sounds and messages.
- `kititems.yml`: generated. The items in each kit, set with `/kits editor`.
- `cooldowns.yml`: generated. When each player can next claim each kit.
- `kitnotes.yml`: generated. The IDs of used Kit Notes.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberKits-1.0.jar`.

## Authors

SBPro, with Claude.
