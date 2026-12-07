# CyberRewards

CyberRewards is a Paper 26.3 rewards plugin for the Cyber network. It's split into sections, and the first one is the
**daily login calendar**.

## Features

- **Daily login calendar**: numbered days (no real dates) with a reward for each. The whole server is on the same
  day, which moves on at midnight in the timezone set in `config.yml`. After the last day it loops back to Day 1 and
  everyone's claims are cleared. Days that pass while the server is offline still count.
- **One claim a day**: each player can claim **today's** reward once. Days they didn't claim are missed and can't
  be claimed later.
- **Calendar menu**: 4 rows of 7 days (up to 28). A glowing chest minecart is today (click to claim), a minecart is
  claimed, a furnace minecart is locked (with the days left), and a hopper minecart is missed.
- **Reminders**: players who haven't claimed today are reminded a few seconds after joining, at midnight, and every
  15 minutes, with a clickable `/dailylogin` link.
- **Safe claiming**: the claim is saved to `dailylogin.yml` before the reward commands run, so it can't be claimed
  twice.

## Setup

1. **Install.** Put `CyberRewards-1.0.jar` in `plugins/` and start the server once to create
   `plugins/CyberRewards/config.yml` and `rewards.yml`.
2. **Set the timezone** in `config.yml` (for example `Europe/London`). Days change at midnight there.
3. **Add the rewards** in `rewards.yml` (see [Configuration](#configuration)), then run `/dailylogin reload`.
4. **Done.** Everyone can open `/daily`. Admins can move the calendar with `/dailylogin setDay <day>`.

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.rewards.dailylogin` | opening the calendar and claiming rewards | everyone |
| `cyber.rewards.admin` | `/dailylogin setDay` and `/dailylogin reload` | op |

## Commands

- `/dailylogin` (alias `/daily`): opens the calendar
- `/dailylogin setDay <day>`: moves the calendar to that day. The next day starts at midnight, and claims for that
  day and later are cleared.
- `/dailylogin reload`: reloads `config.yml` and `rewards.yml`

## Configuration

- `config.yml`: `Timezone` (a Java zone ID, for example `Europe/London`).
- `rewards.yml`: `Rewards.Days.<day>` with:
  - `Display Name`: `&` codes and `&#RRGGBB`
  - `Command`: one command or a list, run from the console. `%player%` is the player's name.

  The number of days is the highest day listed (max 28).
- `dailylogin.yml`: generated. The current day, last reset date and each player's claimed days this cycle.
- `Messages.java`: menu names, lore, colours, sounds, menu materials and messages.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberRewards-1.0.jar`.

## Authors

SBPro, with Claude.
