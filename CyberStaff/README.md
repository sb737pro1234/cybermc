# CyberStaff

CyberStaff is the Cyber network's Paper 26.3 staff plugin: tiered punishments, SUS notes, player reports, an
anticheat, inventory rollback, vanish, freeze, staff mode, staff chat and the staff guide.

## Features

- **Offences** (`/offend`): staff pick a player and a reason, and the punishment is worked out automatically from the
  reason's tier and how many offences the player already has in it. Tiers (`CHAT_1`, `CHAT_2`, `GAME_1` to `GAME_4`)
  go from warnings to mutes to bans, with times like `30m`, `1d` or `7d`. For anything not on the list, use
  `/offend <player> #TIER <custom reason>`. `/offence` lists, changes, removes or resets a player's offences. Ban and
  mute screens use the Cyber colours. `/ban`, `/mute`, `/warn` and `/punish` only point staff to `/offend`.
- **Database**: offences, SUS notes and reports are stored in SQLite by default, or one shared MySQL database so every
  backend server sees the same history. CyberStaff creates its own tables.
- **SUS notes**: `/sus` keeps notes on suspicious players, each with a reason and a confidence from 1 to 5. Clicking a
  player's head opens a dialog to view their inventory or ender chest, spectate, add a note, change confidence or
  remove notes.
- **Reports**: `/report <player>` (everyone) opens a menu of reasons (Hacking, XRay, Autoclicking, Macros, or the full
  list and "Other"). Each reporter can report the same player for the same reason once every 10 minutes. Reported
  players show up in `/sus` with their report counts, and `/reports` shows who reported them.
- **Players menu**: `/players [player]` puts SUS reasons, reports, anticheat flags and punishments in one menu.
  `/inspect <player>` opens a manage dialog (inventory, ender chest, spectate, freeze, SUS reasons, reports) and works
  on offline players.
- **Anticheat**: checks for speed, fly, no-fall, step, spider, jesus, timer, reach, kill aura, auto-clicker, xray,
  fast break, fast place, scaffold and nuker. Flags are paused when the server's TPS drops below 18. Staff with
  `cyber.staff.flags.alerts` see alerts, and `/flags` lists flagged players.
- **Inventory rollback**: inventories, ender chests, health, hunger and XP are backed up on join, quit, death and world
  change (and on demand). `/inventoryrollback` lets staff browse a player's backups, restore them or teleport to where
  they were taken. Uses the same file layout as InventoryRollbackPlus.
- **Vanish**: `/vanish` opens a menu to vanish and set your vanish rules (pick up items, take damage, mob targeting,
  interact, silent chests). Two levels: moderators and admins (admins can see vanished moderators and vanish others).
  Fake join/leave messages are sent when you vanish and unvanish. Per server and not saved.
- **Freeze**: `/freeze <player>` stops a player moving, building, using items, attacking or taking damage, with a
  title on their screen. They can still chat. `/freezeall` (or `/freeze @a`) freezes everyone online.
- **Staff mode**: `/staffmode` saves your inventory, location, gamemode and flight, clears your inventory, and gives you
  flight with no damage or hunger. It's **required** for punishing, `/invsee`, opening other players' ender chests and
  freezing. Leaving restores everything (also after a crash). A blue "STAFF MODE" bossbar shows while it's on.
- **Invsee**: `/invsee <player>` shows an online player's inventory, armour and off-hand live. Read-only unless you have
  `cyber.staff.invsee.modify`.
- **Chat tools**: `/staffchat` (private staff chat), `/chatlock` (only staff can talk), `/clearchat` (with a confirm).
- **Sign**: `/sign` adds a "Signed by" line to the item you're holding.
- **Staff hub and guide**: `/staff` opens the staff hub (players without staff see online staff instead), and
  `/staffguide` explains every staff command in a dialog.

## Setup

1. **Install.** Put `CyberStaff-1.0.jar` in `plugins/` on every backend server and start once to create
   `config.yml`, `punishments.yml`, `anticheat.yml` and `rollback.yml`.
2. **Database.** For one server, the default SQLite (`staff.db`) is fine. To share punishments across servers, set
   `database.type: "mysql"` and fill in the host, port, database, username and password in `config.yml` on every
   server (PebbleHost: Game Panel -> MySQL Databases). Never share the password.
3. **Punishments.** Edit the tiers and reasons in `punishments.yml`, then run `/cyberstaff reload`.
4. **Give permissions.** Everything except `/report` is op-only. A typical setup:
   ```
   /lp group <staff> permission set cyber.staff true
   /lp group <staff> permission set cyber.staff.staffmode true
   /lp group <staff> permission set cyber.staff.chat true
   /lp group <staff> permission set cyber.staff.sus true
   /lp group <staff> permission set cyber.staff.reports true
   /lp group <staff> permission set cyber.staff.invsee true
   /lp group <staff> permission set cyber.staff.vanish true
   /lp group <staff> permission set cyber.staff.freeze true
   /lp group <staff> permission set cyber.staff.flags true
   /lp group <staff> permission set cyber.staff.flags.alerts true
   /lp group <admin> permission set cyber.staff.vanish.admin true
   /lp group <admin> permission set cyber.staff.change true
   /lp group <admin> permission set cyber.staff.remove true
   /lp group <admin> permission set cyber.staff.reset true
   /lp group <admin> permission set cyber.staff.rollback true
   /lp group <admin> permission set cyber.staff.rollback.restore true
   ```

## Permissions

All default to **op** unless shown otherwise.

| Permission | Allows |
| --- | --- |
| `cyber.report` | `/report` (**everyone**) |
| `cyber.staff` | `/offend`, `/offence new` and `list`, `/players`, `/inspect`, `/chatlock`, `/staffguide`, `/cyberstaff` |
| `cyber.staff.check` | checking players in `/players` |
| `cyber.staff.change` | `/offence change` |
| `cyber.staff.remove` | `/offence remove` |
| `cyber.staff.reset` | `/offence reset` |
| `cyber.staff.sus`, `.sus.add`, `.sus.remove` | `/sus`, adding and removing SUS notes |
| `cyber.staff.reports` | `/reports` |
| `cyber.staff.reports.clear` | clearing a player's reports |
| `cyber.staff.chat` | `/staffchat` |
| `cyber.staff.clearchat` | `/clearchat` |
| `cyber.staff.sign` | `/sign` |
| `cyber.staff.invsee` | `/invsee` (view only) |
| `cyber.staff.invsee.modify` | changing items in `/invsee` |
| `cyber.staff.vanish` | `/vanish` (moderator level) |
| `cyber.staff.vanish.admin` | admin vanish level, `/vanish <player>` |
| `cyber.staff.freeze` | `/freeze` |
| `cyber.staff.freeze.all` | `/freezeall` and `/freeze @a` |
| `cyber.staff.staffmode` | `/staffmode` |
| `cyber.staff.flags` | `/flags` |
| `cyber.staff.flags.alerts` | anticheat alerts |
| `cyber.staff.flags.clear` | clearing a player's flags |
| `cyber.anticheat.bypass` | not being checked by the anticheat (**nobody**) |
| `cyber.staff.rollback` | `/inventoryrollback` |
| `cyber.staff.rollback.restore` | restoring backups |
| `cyber.staff.rollback.teleport` | teleporting to where a backup was taken |
| `cyber.staff.rollback.forcebackup` | `/inventoryrollback forcebackup` |
| `cyber.staff.rollback.reload` | `/inventoryrollback reload` |

## Commands

Commands marked *(staff mode)* only work while you're in `/staffmode`.

- `/offend <player> <reason>` or `/offend <player> #TIER <custom reason>`: punish a player *(staff mode)*
- `/offence <new|list|change|remove|reset>`: manage a player's offences (all but `list` need staff mode)
- `/sus`, `/sus add`, `/sus remove`: SUS notes
- `/report <player>`: report a player
- `/reports`: reported players and who reported them
- `/players [player]` (aliases `/check`, `/view`): SUS, reports, flags and punishments
- `/inspect <player>` (alias `/lookup`): the manage player dialog
- `/flags [player]` (alias `/anticheat`): anticheat flags
- `/inventoryrollback [player]` (aliases `/ir`, `/rollbackinventory`): backups. Also `forcebackup <player|all>` and
  `reload`.
- `/invsee <player>` (alias `/inventorysee`): view an inventory *(staff mode)*
- `/vanish [player|list]` (alias `/v`): the vanish menu, or vanish another player
- `/freeze <player|@a>`, `/freezeall`: freeze or unfreeze *(staff mode)*
- `/staffmode` (alias `/sfmode`): toggle staff mode
- `/staffchat`, `/chatlock`, `/clearchat`, `/sign`
- `/staff` (aliases `/mod`, `/moderate`, `/staffmenu`): the staff hub. `/staff help` lists every command.
- `/staffguide` (alias `/stafftutorial`): the staff guide
- `/cyberstaff reload`: reload the config files
- `/ban`, `/mute`, `/warn`, `/punish`: tell you to use `/offend` instead

## Configuration

- `config.yml`: the database (`sqlite` or `mysql`, connection details and pool settings).
- `punishments.yml`: `tiers` (each tier's punishment for the 1st, 2nd, 3rd... offence: `WARNING`, `MUTE` or `BAN`
  with a `duration`) and `reasons` (each reason and its tier).
- `anticheat.yml`: `enabled`, `alerts`, `flag-cooldown-seconds`, `min-tps`, each check on or off, and check settings
  (reach leeway, max CPS, fast place limit, xray ore rules).
- `rollback.yml`: `max-saves` per backup type (join, quit, death, world change, force), `save-empty-inventories`,
  `time-zone` and `time-format`.
- `vanish.yml`: generated. Each staff member's vanish rules.
- `backups/`: generated. Inventory backups.
- `staffmode/`: generated. Saved inventories of players in staff mode.
- `Messages.java`: all text, colours, ban and mute screens.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberStaff-1.0.jar`.

## Authors

SBPro, with Claude.
