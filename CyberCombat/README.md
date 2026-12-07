# CyberCombat

CyberCombat is a Paper 26.3 combat tag plugin. Hitting another player puts you both in combat for 15 seconds, and
logging out during that time kills you and drops your items.

## Features

- **Combat tag**: hitting a player (melee or projectile) tags both players for 15 seconds. Every hit resets the
  timer. The time left is shown in the action bar, with a message when you enter and leave combat.
- **No commands in combat**: every command is blocked while tagged.
- **Combat logging**: leaving while tagged kills you, drops your whole inventory (armour and off-hand included) where
  you stood, and tells the server. When you next join you see a "You died" title explaining why.
- **Deaths end combat**: dying takes you out of combat, and your killer too.
- **Safe restarts**: `/stop`, `/restart`, `/reboot` (CyberServerUtils) and console restarts take everyone out of
  combat first, so the shutdown kick never counts as combat logging.
- **Staff bypass**: players with `cyber.combatlog.override` can use commands and leave freely while tagged.

## Setup

1. **Install.** Put `CyberCombat-1.0.jar` in `plugins/` and restart the server.
2. **Staff bypass (optional).** Ops already have it. For other staff:
   ```
   /lp group <staff> permission set cyber.combatlog.override true
   ```

## Permissions

| Permission | Allows |
| --- | --- |
| `cyber.combatlog.override` | using commands and logging out while in combat (op by default) |

## Commands

None.

## Configuration

There is no config file.

- `CombatManager.java`: `COMBAT_TIME`, the combat tag length in seconds (15).
- `Messages.java`: all text and colours (action bar, combat messages, combat log broadcast, "You died" title).

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberCombat-1.0.jar`.

## Authors

SBPro, with Claude.
