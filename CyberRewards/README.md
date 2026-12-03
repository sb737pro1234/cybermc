# CyberRewards

CyberRewards is a Paper 26.3 rewards plugin for the Cyber network. It is split into sections; the first is the
**daily login calendar**.

## Daily login

A calendar of numbered days (no real dates). The whole server is on the same day, which moves on at midnight in the
timezone set in `config.yml`. After the last day it loops back to Day 1 and everyone's claims are cleared.

Each player can claim **today's** reward once. Past days they didn't claim are missed and can't be claimed later.
Days that pass while the server is offline still count.

- **Menu:** 4 rows, 7 days per row (up to 28 days), rewards only. Chest minecart (glowing, click to claim) = today,
  minecart = claimed, furnace minecart = locked (with days left), hopper minecart = missed.
- **Notifications:** players who haven't claimed today's reward are reminded a few seconds after joining, at midnight,
  and every 15 minutes (with a clickable `/dailylogin` link).
- **Claiming:** saved to `dailylogin.yml` before the reward commands run, so it can't be claimed twice.

## Commands

- `/dailylogin` (alias `/daily`): opens the calendar
- `/dailylogin setDay <day>` (admin): moves the calendar to that day; the next day starts at midnight. Claims for that
  day and later are cleared.
- `/dailylogin reload` (admin): reloads `config.yml` and `rewards.yml`

Permissions: `cyber.rewards.dailylogin` (calendar, default: everyone), `cyber.rewards.admin` (default: op)

## Configuration

- `config.yml`: `Timezone` (Java zone id, e.g. `Europe/London`).
- `rewards.yml`: `Rewards.Days.<day>` with `Display Name` (& codes and `&#RRGGBB`) and `Command` (one command or a
  list, run from console, `%player%` is replaced). The number of days is the highest day listed (max 28).
- `dailylogin.yml`: generated. Current day, last reset date and each player's claimed days this cycle.
- `Messages.java`: GUI names, lore, colours, sounds, menu materials and messages.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberRewards-1.0.jar`.

## Authors

SBPro, with Claude.
