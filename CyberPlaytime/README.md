# CyberPlaytime

CyberPlaytime is a Paper 26.3 playtime plugin for the Cyber network: `/playtime`, a `/playtop` leaderboard and
one-time playtime milestone rewards.

Playtime is read from the vanilla `PLAY_ONE_MINUTE` statistic (total ticks played), so it already includes everything
players had before this plugin was added.

## Commands

- `/playtime [player]`: shows your playtime, or another player's (online or offline)
- `/playtop` (aliases `/playtimetop`, `/topplaytime`): opens the top 45 players by playtime, with your own position in slot 49
- `/playtop reload` (`cyber.admin`): rebuilds the cached leaderboard
- `/playtime rewards` (or `/playtimerewards`, `/ptrewards`): opens the rewards menu
- `/playtime rewards reset <player> [milestone]` (admin): makes a milestone (or all of them) claimable again

Permissions: `cyber.playtop` (`/playtime`, `/playtop`, default: everyone), `cyber.playtime.rewards` (rewards menu,
default: everyone), `cyber.playtime.admin` (reset, default: op)

## Playtime rewards

Milestones are one-time rewards for reaching a total playtime (1h, 3h, 6h, ... 30d). Each player can claim each
milestone once.

- **Menu:** lime dye (glowing) = claimable, gray dye = claimed, red dye = locked (with time left and a progress bar).
  Click a claimable milestone to claim it. Slot 49 shows your playtime and how many rewards you've claimed.
- **Notifications:** a few seconds after joining, players are told how many rewards they can claim. While online,
  they get a message (with a clickable `/playtime rewards` link) and a sound each time a new milestone unlocks.
- **Claiming:** the claim is saved to `claimed.yml` before the reward commands run, so it can't be claimed twice.
- Playtime comes from the vanilla statistic, so players who already had playtime can claim the milestones they've passed.

## Placeholders (PlaceholderAPI)

- `%cyberplaytime_formatted%`: compact playtime, e.g. `5m`, `1h 10m` or `2d 5h`

## Configuration

- `Rewards.java`: the milestones: id, name, playtime needed, menu slot, reward lore and the console commands run on
  claim (`%player%` is replaced). Changing a milestone's id makes it claimable again for everyone.
- `Messages.java`: GUI names, lore, colours, sounds, menu materials and messages.
- `claimed.yml`: generated. Which milestones each player has claimed.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberPlaytime-1.0.jar`.

## Authors

SBPro, with Claude.
