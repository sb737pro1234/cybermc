# CyberCoins

CyberCoins is a Paper 26.3 plugin that adds Cyber Coins, a second currency players earn by playing and spend in the
Coin Shop on ranks, keys and other rewards.

## Features

- **Earning coins**: every online player gets 1 coin every 15 minutes of playtime (one shared timer for everyone),
  with an action bar and chat message. Killing another player gives 5 coins.
- **Coins menu**: `/coins` shows your balance and buttons for the shop and the leaderboard.
- **Coin Shop**: `/coinshop` opens a 6 row shop built from `shop.yml`. Clicking an item opens a confirmation menu;
  confirming takes the coins first, then runs the item's command from the console. Not enough coins plays an error
  sound and tells you how many you need.
- **Display items set in-game**: hold any item and run `/coins shop setDisplayItem <id>` to use it as that shop
  item's icon, with its exact name, lore, enchantments and other data.
- **Leaderboard**: `/coinstop` shows the 45 richest players in a menu.
- **Paying**: `/paycoins <player> <amount>` sends coins to another player.
- **Bank notes**: `/withdrawcoins <amount>` turns coins into a paper note that can be traded or stored. Right-click
  it to redeem. Every note has its own ID and can only be redeemed once, so copies (for example from a dupe) are
  refused.
- **Amounts** are shown short (`1.5k`, `2m`, `3b`, `t`, `q`), and balances can never go below zero.
- **PlaceholderAPI** (optional): `%cybercoins_balance%` / `%cybercoins_coins%`.

## Setup

1. **Install.** Put `CyberCoins-1.0.jar` in `plugins/` (with [PlaceholderAPI](https://modrinth.com/plugin/placeholderapi)
   if you want the placeholders) and start the server once to create `plugins/CyberCoins/shop.yml`.
2. **Build the shop.** Add each product under `Shop.Items` in `shop.yml` (see [Configuration](#configuration)), then
   run `/coins reload`.
3. **Set the icons.** For each product, hold the item you want it to look like and run
   `/coins shop setDisplayItem <id>`.
4. **Permissions.** Players can already use `/coins`, the shop, paying and withdrawing. Only ops can give, take or
   set coins, set display items, and reload. To let staff manage coins:
   ```
   /lp group <admin> permission set cyber.coins.give true
   /lp group <admin> permission set cyber.coins.take true
   /lp group <admin> permission set cyber.coins.set true
   ```

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.coins.use` | `/coins` and the coins menu | everyone |
| `cyber.coins.shop` | the Coin Shop | everyone |
| `cyber.coins.pay` | `/paycoins` | everyone |
| `cyber.coins.withdraw` | `/withdrawcoins` (bank notes) | everyone |
| `cyber.coins.balance.others` | `/coins balance <player>` | everyone |
| `cyber.coins.give` | `/coins give` | op |
| `cyber.coins.take` | `/coins take` | op |
| `cyber.coins.set` | `/coins set` | op |
| `cyber.coins.shop.setdisplayitem` | `/coins shop setDisplayItem` | op |
| `cyber.coins.reload` | `/coins reload` | op |

## Commands

- `/coins` (aliases `/coin`, `/c`): the coins menu
- `/coins balance [player]`: show a balance
- `/coinshop` (alias `/coinsshop`) or `/coins shop`: the Coin Shop
- `/coinstop` (alias `/cointop`) or `/coins top`: the leaderboard
- `/paycoins <player> <amount>` or `/coins pay <player> <amount>`: pay another player
- `/withdrawcoins <amount>` (aliases `/coinswithdraw`, `/coinwithdraw`) or `/coins withdraw <amount>`: make a bank note
- `/coins give <player> <amount>`, `/coins take <player> <amount>`, `/coins set <player> <amount>`
- `/coins shop setDisplayItem <id>`: use the item in your hand as a shop item's icon
- `/coins reload`: reload `shop.yml`

## Configuration

- `shop.yml`: the Coin Shop. Each product under `Shop.Items` has:
  - `Display Name`: shown in the shop, the confirmation menu and the purchase message (`&` and `&x&R&R&G&G&B&B` colours)
  - `Cost`: coins it costs
  - `Command`: run by the console after paying. `%player%` is the buyer's name.
  - `Slot`: menu slot `0`-`53`. Slot `49` is reserved for your balance.
  - `Display Item`: set in-game with `/coins shop setDisplayItem <id>`, not by hand
- `players.yml`: player balances (written by the plugin).
- `banknotes.yml`: IDs of redeemed bank notes (written by the plugin).
- `CyberCoins.java`: the 15 minute reward timer. `PlayerKillListener.java`: `KILL_REWARD` (5).
- `Messages.java`: all text, titles, colours and sounds.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberCoins-1.0.jar`.

## Authors

SBPro, with Claude.
