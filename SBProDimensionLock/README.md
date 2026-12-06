# SBProDimensionLock

SBProDimensionLock is a Paper 26.3 plugin that locks the Overworld, the Nether or the End, with optional unlock
timers, bossbars and an unlock announcement.

## Features

- **Locks by dimension type**: locking the Nether covers every nether world (same for the Overworld and the End).
- **No way in**: portals, `/tp`, plugin teleports and riding a boat/minecart through a portal are all blocked. Players
  standing in a portal get a reminder (every few seconds) and a small push out of it.
- **Sent back out**: anyone who ends up inside a locked dimension anyway (logged out there, was inside when it got
  locked, respawn anchor) is sent back to where they were before they entered it. If that's unknown, they go to their
  bed/anchor, then the main world's spawn.
- **Unlock timers**: pick the day, month, year, hour and minute (every 5 minutes) in a menu. Times are UK time
  (Europe/London, follows GMT/BST). Setting a timer on an unlocked dimension locks it until then.
- **Bossbars** (can be turned off): everyone sees one per locked dimension, in its colour (green Overworld, red Nether,
  yellow End). With a timer it counts down (and the bar empties); without one it says "[Dimension] is locked."
- **Unlocking** (by timer or by hand) shows everyone a title, plays a sound and announces it in chat.

## Commands

| Command | Description | Permission |
| --- | --- | --- |
| `/dimensions` | Shows which dimensions are locked and when they unlock | everyone |
| `/dimensions admin` | Opens the admin menu (lock/unlock, unlock times, bossbars) | `dimensionlock.admin` |
| `/dimensions lock <overworld\|nether\|end>` | Locks a dimension | `dimensionlock.admin` |
| `/dimensions unlock <overworld\|nether\|end>` | Unlocks a dimension (with the announcement) | `dimensionlock.admin` |
| `/dimensions bossbars <on\|off>` | Turns the bossbars on or off | `dimensionlock.admin` |

Aliases: `/dimension`, `/dimlock`.

## Permissions

- `dimensionlock.admin` (op): the admin menu and commands.
- `dimensionlock.bypass` (nobody by default, not even ops): enter locked dimensions.

## Files

- `dimensions.yml`: what's locked, unlock times and the bossbar setting.
- `returns.yml`: where each player was before entering each dimension.

## Authors

- SBPro
- Claude (Anthropic)
