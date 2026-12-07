# CyberMastery

CyberMastery is a Paper 26.3 progression plugin. Every "type" (a block, mob, crop, wood or fish) has its own level
from 0 to 45, spread over five categories. Levelling up pays Cyber Coins and raises your sell prices.

## Features

- **Five categories**: **Blocks**, **Slaying**, **Farming**, **Foraging** and **Fishing**. Blocks types are sorted into
  groups: Stones, Ores, Dirt & Sand, Nether, End, Building and Wood Blocks.
- **Types**: every type levels from 0 to 45. Variants fold into their parent type (stone brick stairs, slabs and walls
  all count as Stone Bricks; deepslate ores count as the normal ore). Rarer types give more points per action (Stone
  1, Diamond Ore 25, Ancient Debris 100, Warden 1000).
- **Clean level costs**: level `n` costs `unit x shape(n)`, where shape is 1, 2, 4, 6, 8 ... (+2 per level). Level 45
  always totals `1981 x unit`: Blocks unit 20 (39,620 total), Foraging 15 (29,715), Farming 25 (49,525), Slaying and
  Fishing 5 (9,905).
- **Actions, not points**: menus show what to do, worked out from the points, for example `Mine Stone: 5/15` (done
  this level / needed this level). Each of the 45 levels shows the total needed to reach it (`Mine Stone: 260/420`).
  Counts round up, so they always add up.
- **Total Mastery**: every type level added up (for example 44/5,490).
- **Menus**: `/mastery` (alias `/m`) opens the main menu, then category menus, Blocks group menus and a type menu
  showing all 45 levels. The whole system is explained in-game: How Mastery Works (main menu), How [Category] Works
  (each category menu), and every type's lore.
- **Coins** (CyberCoins) are given automatically on level-up: 1 per level, 3 on every 5th level and 10 on every 10th
  level (instead of, not on top), so 91 coins per type at level 45. Levels reached before coins existed (or while
  CyberCoins was off) are paid when the player joins. The type menu shows each level (lime pane = reached, red = not
  yet) and its coins.
- **Sell bonus** (with CyberEconomy): each category boosts the sell price of its own items in `/shop` and `/sell`
  (Blocks: ores and mined blocks, Slaying: mob drops, Farming: crops, Foraging: wood, Fishing: fish and treasure). A
  category has 10 milestones, one per 10% of its levels, each worth +7.5%, so every type at 45 (Category Master) =
  1.75x. The action bar shows new milestones. `/sellmultiplier` and the main menu's Sell Bonus button show every
  category's multiplier.
- **Level-up feedback**: action bar every level (`MASTERY » Reached Stone 6!`), title and sound every 5th level, and a
  server-wide announcement at level 45. Several level-ups from one action only show the highest.
- **Leaderboard**: `/mastery top` opens the top 45 players by total levels, laid out like `/coinstop`, with your own
  position in the bottom row. Offline players are included.
- **PlaceholderAPI** (optional): see [Placeholders](#placeholders).

### How progress is earned

| Category | Points from |
| --- | --- |
| Blocks | Mining natural blocks. Placing gives 25% once per position, ever, with an hourly cap per type. |
| Slaying | Killing adult mobs (spawner mobs count, babies and players don't). |
| Farming | Breaking fully grown crops. Sugar cane, cactus, bamboo and kelp count every grown piece, never the placed base. Sweet berries count when picked or broken fully grown. |
| Foraging | Mining natural logs, stems, wood and hyphae (trees from saplings count). Oak, spruce, birch, jungle, acacia, dark oak, mangrove, cherry, pale oak, poplar, crimson and warped. Wood Blocks (planks) cover the same woods plus bamboo. |
| Fishing | Catching cod, salmon, pufferfish and tropical fish. Treasure and junk don't count. |

### Anti-exploit

- Player-placed block positions are stored in each chunk's data (no database). Mining a placed block gives nothing.
- Placement points are given once per position, ever, so placing and breaking in the same spot can't be farmed.
- Flags follow blocks moved by pistons and falling sand/gravel, and are cleaned up when blocks explode, burn, wash
  away, break from physics or are taken by mobs.
- Blocks made by lava and water (stone and basalt generators) count as natural, so generators give points.
  Cobblestone isn't a type at all, so cobblestone generators give nothing. Placed concrete powder that hardens stays
  "placed".
- Creative-mode players earn nothing (configurable).
- Only blocks of tracked types are flagged, so normal building doesn't fill chunk data.

## Setup

1. **Install.** Put `CyberMastery-1.0.jar` in `plugins/`. CyberCoins (level-up coins), CyberEconomy (sell bonus) and
   [PlaceholderAPI](https://modrinth.com/plugin/placeholderapi) are optional. Start the server once to create
   `config.yml`, `mastery.yml` and `sell-bonus.yml`. A summary of types per group is printed in the console on the
   first run.
2. **Check the settings** in `config.yml` (see [Configuration](#configuration)) and run `/mastery reload`.
3. **Update CyberEconomy's sell lore.** To show the bonus in the shop, add `%sellMultiplier%` and `%masteryCategory%`
   to the `multiplied` sell lore in CyberEconomy's `config.yml`.
4. **Done.** Everyone can use `/mastery`. Admin commands are op-only.

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.mastery.use` | `/mastery`, `/masterytop` and `/sellmultiplier` | everyone |
| `cyber.mastery.reload` | `/mastery reload` | op |
| `cyber.mastery.admin` | `/mastery give`, `set`, `reset` and `check` | op |

## Commands

- `/mastery` (alias `/m`): the main menu
- `/mastery top` (or `/masterytop`): the leaderboard
- `/sellmultiplier` (aliases `/sellmultipliers`, `/sellbonus`): the Sell Multipliers menu (click a category to open it)
- `/mastery reload`: reloads `config.yml`, `mastery.yml` and `sell-bonus.yml`. Player progress is kept.
- Admin and testing commands (online players only; types use their IDs from `mastery.yml`, for example `stone`,
  `diamond_ore`, `zombie`, and tab-complete):
  - `/mastery give <player> <type> <levels>`: gives whole levels, with action bars, titles, sounds and the level 45
    broadcast
  - `/mastery set <player> <type> <level>`: sets a type to the start of a level, silently
  - `/mastery reset <player> [type]`: resets one type, or every type (re-levelling pays coins again)
  - `/mastery check`: shows whether the block you're looking at is tracked, player-placed, and has already given
    placement points

## Placeholders

All placeholders return plain numbers and work for offline players.

| Placeholder | Returns |
| --- | --- |
| `%cybermastery_total%` | total levels: every type level added up |
| `%cybermastery_total_max%` | highest possible total levels (types x 45) |
| `%cybermastery_blocks%`, `_slaying`, `_farming`, `_foraging`, `_fishing` | levels in that category |
| `%cybermastery_level_<type>%` | a single type's level, for example `%cybermastery_level_stone%` |
| `%cybermastery_sellbonus_<category>%` | that category's sell bonus, for example `1.15x` |

## Configuration

- `config.yml`: creative mode, autosave interval, level 45 broadcast, placement percent and hourly cap.
- `mastery.yml`: categories, units, groups, types, points per action and the materials / mobs each type includes
  (`*` wildcards supported, for example `*_WOOL`).
- `sell-bonus.yml`: which items each category boosts (`*` wildcards supported) and the % per milestone (default 7.5,
  so 1.75x max).
- `data/<uuid>.yml`: generated. Each player's progress (stored in quarter-points) and the highest level paid coins per
  type. Loaded before join, autosaved every 5 minutes, saved on quit and on shutdown.
- `totals.yml`: generated. Every player's total levels and levels per category, so placeholders work offline.
- `Messages.java`: all text, titles, colours (`#00AAFF` and white) and sounds.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberMastery-1.0.jar`. `mvn test` runs the level table unit tests.
CyberEconomy depends on this plugin, so run `mvn install` here before building CyberEconomy.

## Authors

SBPro, with Claude.
