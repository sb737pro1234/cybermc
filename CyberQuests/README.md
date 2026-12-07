# CyberQuests

CyberQuests is a Paper 26.3 quest plugin for the Cyber network. New players work through a step-by-step Tutorial
that teaches the server's features, then unlock the Quest Board: four repeating quests that pay Cyber Coins.

## Features

- **Quest hub**: `/quests` opens the hub with the **Tutorial** (slot 11) and the **Quest Board** (slot 15). The Quest
  Board is locked (and says so) until the Tutorial is finished.
- **Tutorial**: every player, including existing ones, starts here. Steps are done one at a time, in order, and each
  gives a small themed item reward (never coins). Rewards that don't fit are dropped at the player's feet.

  | # | Quest | Reward |
  | --- | --- | --- |
  | 1 | Do /tutorial | 3 Bread |
  | 2 | Do /rtp | 1 Compass |
  | 3 | Do /kits | 1 Bundle |
  | 4 | Break your first log (any log) | 3 Oak Logs |
  | 5 | Break 16 logs | 2 Apples |
  | 6 | Craft a Crafting Table | 8 Sticks |
  | 7 | Do /homes | 1 White Bed |
  | 8 | Do /dailylogin | 1 Cake |
  | 9 | Craft a Wooden Pickaxe | 10 Cobblestone |
  | 10 | Mine 16 Stone (or Deepslate) | 3 Bread |
  | 11 | Craft a Stone Pickaxe | 4 Torches |
  | 12 | Do /alliance create | 1 Stone Sword |
  | 13 | Mine 8 Coal Ore | 8 Cobblestone |
  | 14 | Do /mastery | 5 Bottles o' Enchanting |
  | 15 | Do /shop | 1 Chest |
  | 16 | Craft a Furnace | 4 Coal |
  | 17 | Cook 4 food (any cooked meat or fish) | 1 Smoker |
  | 18 | Do /sell | 1 Barrel |
  | 19 | Kill 5 hostile mobs (zombie/skeleton/spider/creeper variants) | 8 Arrows |
  | 20 | Do /coins | 3 Gold Nuggets |
  | 21 | Do /alliance | 1 White Banner |
  | 22 | Mine 6 Iron Ore | 8 Coal |
  | 23 | Smelt 6 Iron Ingots | 1 Shield |
  | 24 | Craft a Bucket | 1 Fishing Rod |
  | 25 | Craft an Iron Pickaxe | 16 Torches |
  | 26 | Mine a Diamond | 1 Golden Apple |
  | 27 | Do /spawn | 3 Steak + Quest Board unlocked |

  - **Tutorial menu** (54 slots, also opened with `/tutorial`): an info book, the steps in rows (up to 27), the Quest
    Board goal straight after the last step and a Back button. Done steps are lime glass, the current step shows its
    item with progress, and later steps are gray glass.
  - **Progress display**: a permanent green boss bar shows the current step and its progress from the first join until
    the Tutorial is finished. After each step, the action bar shows overall progress towards the Quest Board.
  - **Command quests** detect any typed command by its label, including other plugins' commands. Aliases count as
    their main command (add the server's aliases to `Aliases.java`, for example `/sellall` -> `/sell`). A quest can
    name a subcommand too (`alliance create`, first argument only). `plugin:command` forms count, and a command still
    counts if another plugin cancels it.
  - While the Tutorial is unfinished, no Quest Board quests are assigned, progressed or refilled.
- **Quest Board**: every player has 4 independent quest slots.
  - New quests are **Normal** and reward 10 coins. A Normal quest can be made **Easy** for 2 coins (Easify, with a
    confirm menu). Easy quests reward 5 coins and can't be Easified again.
  - **Slot cooldowns**: completing a quest puts only that slot on a 5 minute cooldown. A barrier shows the time left,
    and a new Normal quest is assigned automatically (with a chat message) when it ends. Cooldowns survive restarts.
  - Ore quests count both the normal and deepslate ore. Farming quests count fully grown crops only (replanting is
    fine). Smelting quests count items taken out of a furnace, smoker or blast furnace.
- **No farming placed blocks**: mining quests (Tutorial and Quest Board) only count natural blocks. Player-placed blocks
  are tracked in chunk data (survives restarts) and ignored when broken, following pistons, falling blocks and
  explosions.
- **Private messages**: completion messages only go to that player, for example
  `QUESTS » You completed quest "Break 16 logs" and received 2 Apples.`

## Setup

1. **Install.** Put `CyberQuests-1.0.jar` in `plugins/` next to CyberCoins (required) and restart the server.
2. **Add your aliases.** If the server has command aliases (for example `/sellall` for `/sell`), add them to
   `Aliases.java` so they count for command quests, and rebuild.
3. **Done.** Everyone can use `/quests` and `/tutorial`. `/help` opens the Tutorial instead of Bukkit's help.

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.quests.admin` | `/quests reload`, `reset`, `give` and `tutorial` | op |

`/quests` and `/tutorial` need no permission.

## Commands

- `/quests` (aliases `/q`, `/missions`, `/tasks`): the quest hub
- `/tutorial` (alias `/help`): opens the Tutorial directly. `/help` is rewritten to `/tutorial` before Bukkit's own
  help runs.
- `/quests reload`: reload the plugin
- `/quests reset <player>`: wipes all quest data, including the Tutorial
- `/quests give <player> <quest>`: gives a Quest Board quest (the player must have finished the Tutorial)
- `/quests tutorial <player> <next|finish|reset>`: skip the current step (no reward), finish the whole Tutorial
  (unlocks the Quest Board), or send the player back to step 1

## Configuration

- `Quests.java`: Quest Board quest definitions.
- `Tutorial.java`: Tutorial steps, icons and rewards.
- `Aliases.java`: command aliases that count for command quests (for example `/wild` for `/rtp`).
- `players.yml`: generated. Each player's Tutorial step and progress, quest slots and cooldowns.
- `Messages.java`: menu names, lore, colours and messages.

Rewards and the Easify cost use CyberCoins directly.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberQuests-1.0.jar`. Requires CyberCoins.

## Authors

SBPro, with Claude.
