# SBProDimensionLock

SBProDimensionLock is a Paper 26.3 plugin that locks the Overworld, the Nether or the End, with optional unlock
timers, bossbars and an unlock announcement.

## Features

- **Locks by dimension type**: locking the Nether covers every nether world (the same for the Overworld and the End).
- **No way in**: portals, `/tp`, plugin teleports and riding a boat or minecart through a portal are all blocked.
  Players standing in a portal get a reminder (every few seconds) and a small push out of it.
- **Sent back out**: anyone who ends up inside a locked dimension anyway (logged out there, was inside when it got
  locked, respawn anchor) is sent back to where they were before they entered it. If that's unknown, they go to their
  bed or anchor, then the main world's spawn.
- **Unlock timers**: pick the day, month, year, hour and minute (every 5 minutes) in a menu. Times are UK time
  (Europe/London, follows GMT/BST). Setting a timer on an unlocked dimension locks it until then.
- **Bossbars** (can be turned off): everyone sees one per locked dimension, in its colour (green Overworld, red
  Nether, yellow End). With a timer it counts down and the bar empties; without one it says "[Dimension] is locked."
- **Unlock announcement**: unlocking (by timer or by hand) shows everyone a title, plays a sound and announces it in
  chat.

## Setup

1. **Install.** Put `SBProDimensionLock-1.0.jar` in `plugins/` and restart the server.
2. **Lock a dimension.** Run `/dimensions admin` and click a dimension to lock it, or use
   `/dimensions lock nether`.
3. **Set an unlock time (optional).** In the admin menu, open a dimension's unlock time and pick the date and time
   (UK time). The dimension unlocks by itself then, with the announcement.
4. **Bypass (optional).** Nobody can get in while it's locked, not even ops. To let someone in:
   ```
   /lp user <player> permission set dimensionlock.bypass true
   ```

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `dimensionlock.admin` | the admin menu, lock, unlock and bossbars | op |
| `dimensionlock.bypass` | entering locked dimensions | nobody |

`/dimensions` itself needs no permission.

## Commands

- `/dimensions` (aliases `/dimension`, `/dimlock`): shows which dimensions are locked and when they unlock
- `/dimensions admin`: opens the admin menu (lock/unlock, unlock times, bossbars)
- `/dimensions lock <overworld|nether|end>`: locks a dimension
- `/dimensions unlock <overworld|nether|end>`: unlocks a dimension (with the announcement)
- `/dimensions bossbars <on|off>`: turns the bossbars on or off

## Configuration

- `dimensions.yml`: what's locked, unlock times and the bossbar setting (written by the plugin).
- `returns.yml`: where each player was before entering each dimension (written by the plugin).
- `Messages.java`: all text, colours and sounds.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/SBProDimensionLock-1.0.jar`.

## Authors

SBPro, with Claude.
