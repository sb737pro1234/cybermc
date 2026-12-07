# CyberEconomy

CyberEconomy is a Paper 26.3 economy add-on for the Cyber network with five parts: a **shop**, **trading**, an
**auction house**, **money notes** and **/pay**. Everything uses the server's Vault economy; shop sections can use
CyberCoins instead.

The shop is based on EconomyShopGUI 7.3.4 and keeps its config layout (`config.yml`, `sections/` and `shops/`)
without its extra features. Trading, the auction house and money notes have no config: their settings are fixed in
`Settings.java` and match the old AxTrade and DonutAuction configs.

## Features

- **Shop**: `/shop` (alias `/market`) opens the shop. Messages use the **SHOP** prefix.
  - **Sections**: `sections/<name>.yml` is the section (slot, title, item, hidden, sub-section, display-item,
    hide-if-no-perms, fill-item, item-layout, nav-bar, economy) and `shops/<name>.yml` (same name and sub folder)
    holds its pages and items. The defaults are the server's old EconomyShopGUI shops (18 sections), converted to
    this layout. Items with `section: <name>` open a sub section, and items without buy and sell are display only.
    A section with `commands:` has no items: clicking it runs the commands instead (as the player, or
    `console: ...`), like the CoinShop section that runs `/coinshop`.
  - **Items**: material, name (shop only), displayname (the real item name), lore, buy, sell, slot, stack-size,
    enchantments, potiontypes, skullowner, armorcolor, enchantment-glint, instrument, firework options,
    ominous-strength, recipes and `commands` (command items run console commands instead of giving an item;
    `%player%` is the buyer). Prices are for the stack size. No price = not shown, `-1` = disabled.
  - **Item menu** (`menus.yml`): clicking a shop item opens a 3 row menu: sell inventory / sell stack / sell 1 on the
    left, the item with a back barrier under it in the middle, and buy 1 / buy stack / buy inventory on the right.
    Buttons show the amount and total, and only appear when the item can be bought or sold. Everything is instant
    except buy inventory, which uses the standard confirm menu, and the menu stays open after each click. Command
    items only have buy 1 and buy 64. Results show in chat and/or the action bar (`transaction-messages`).
  - **Economies**: Vault, or CyberCoins per section (`economy: CYBERCOINS`). Coin prices round up when buying and
    down when selling.
  - **Discounts**: per section (or `all`) in `config.yml`, given with `cyber.shop.discount.<name>`. Turned off in
    `config.yml` for now.
  - **Mastery sell bonus**: with CyberMastery installed, each mastery category boosts the sell price of its own items
    (Farming crops, Foraging wood, ...) up to 1.75x, in `/shop` and `/sell`. Shown in the item lore
    (`%sellMultiplier%`, `%masteryCategory%` in the `multiplied` sell lore).
  - Prices are shortened (5.4k), every sale is logged to `transactions.log` and the console, and spectators can't
    use the shop.
- **Sell menu**: `/sell` opens a menu to drop items into. Everything that matches a shop item is sold when it closes
  and the rest is given back. The last slot shows the live total; clicking it sells straight away. Renamed and lored
  items can be sold (config). Shulker contents aren't sold yet.
- **Worth**: `/worth [item]` shows the buy and sell price of the item in your hand or the named item.
- **Trading**: `/trade <player>` sends a request with clickable **[ACCEPT]** / **[DENY]** buttons. If they already sent
  you one, the trade opens straight away. Requests expire after 120 seconds, there's no distance limit, and players
  can turn requests off in CyberSurvival's `/settings` (General).
  - **Items only**: money can't be added to a trade (use `/pay`).
  - **Menu**: your offer on the left (20 slots, normal item moving and shift-click) and a read-only copy of your
    partner's offer on the right, split by a blue divider. You can't fill more slots than your partner has empty
    inventory slots.
  - **Accepting**: both players accept, then a 5 second countdown runs (the amount on the green concrete). Any
    change to either offer cancels both accepts.
  - **Cancelling**: closing the menu, leaving, moving, interacting or running a command (after the first second)
    cancels the trade and returns everyone's items. Open trades are cancelled when the server stops.
- **Auction house**: `/ah` opens the browser. Messages use the **AUCTION** prefix.
  - 45 listings per page, sort (recently listed, ending soon, lowest/highest price), category filter (left/right-click
    to cycle), search (typed in an anvil menu), refresh and **Your Items**. `/ah <item>` opens it already searching.
  - `/ah sell <price>` lists the whole stack in your main hand ($1 to $1,000,000,000,000) after a confirm menu.
  - **Listing limits**: 9 active listings by default; `cyber.auction.listings.18` / `.27` / `.36` / `.45` raise it.
    In **Your Items**, empty slots you can still use are gray glass panes and slots past your limit are red.
  - Buying pays the seller straight away; offline sellers get a summary when they next join.
  - Listings expire after 7 days. Expired items stay in **Your Items** until reclaimed, and active listings can be
    cancelled there too.
  - Stored in SQLite (`auctions.db`). Every change is saved before items or money move.
- **Money notes**: `/withdraw <amount>` turns money into a paper Money Note; right-click it to redeem. Every note has a
  unique ID and used IDs are saved before the money is given, so copies only work once. Money notes can't be used in
  crafting.
- **Pay**: `/pay <player> <amount>` pays an online player after a confirm menu (amounts like `500` or `2.5k`).

Left out of the shop on purpose: /sellall, /sellgui, /editshop, /shopgive, shop stands, seasons, item requirements,
damaged and enchanted item selling, transaction limits, Bedrock forms, DiscordSRV, language files, join message and
level money.

## Setup

1. **Install.** Put `CyberEconomy-1.0.jar` in `plugins/` with [Vault](https://www.spigotmc.org/resources/vault.34315/)
   and an economy plugin (for example EssentialsX). CyberCoins and CyberMastery are optional. Start the server once
   to copy the default `config.yml`, `menus.yml`, `sections/` and `shops/`.
2. **Edit the shop.** Change prices and items in `shops/`, and section layout in `sections/`, then run
   `/cybereconomy reload`.
3. **Give listing limits.** Players can already use everything. Give higher ranks more auction listings:
   ```
   /lp group knight permission set cyber.auction.listings.18 true
   /lp group lord permission set cyber.auction.listings.27 true
   /lp group king permission set cyber.auction.listings.36 true
   /lp group cyber permission set cyber.auction.listings.45 true
   ```
4. **Crate rewards (optional).** Use `/banknote give <amount> <player>` from the console in crate rewards to give
   money notes without taking money.

## Permissions

| Permission | Allows | Default |
| --- | --- | --- |
| `cyber.shop` | `/shop` | everyone |
| `cyber.shop.section.<section>` | opening that shop section | everyone |
| `cyber.shop.others` | `/shop <section> <player>` | op |
| `cyber.shop.itemindexes` | seeing where shop items are in the shop files (in their lore) | op |
| `cyber.shop.discount.<name>` | that discount from `config.yml` | nobody |
| `cyber.sell` | `/sell` | everyone |
| `cyber.worth` | `/worth` | everyone |
| `cyber.economy.reload` | `/cybereconomy reload` | op |
| `cyber.trade` | trading | everyone |
| `cyber.auction` | browsing and buying in the auction house | everyone |
| `cyber.auction.sell` | listing items (9 active listings) | everyone |
| `cyber.auction.listings.18` / `.27` / `.36` / `.45` | that many active listings (Knight / Lord / King / Cyber) | nobody |
| `cyber.withdraw` | `/withdraw` | everyone |
| `cyber.banknote.give` | `/banknote give` | op |
| `cyber.pay` | `/pay` | everyone |

## Commands

- `/shop` (alias `/market`), `/shop <section>`, `/shop <section> <player>`: open the shop or a section
- `/sell`: the sell menu
- `/worth [item]`: buy and sell price ("Unsellable" if it can't be sold)
- `/cybereconomy reload`: reload `config.yml` and the shop sections
- `/trade <player>`, `/trade accept <player>`, `/trade deny <player>`
- `/ah` (aliases `/auction`, `/auctionhouse`), `/ah <item>`, `/ah sell <price>`
- `/withdraw <amount>` (alias `/withdrawmoney`): make a money note
- `/banknote give <amount> [player]`: give a money note without taking money and without a "Withdrawn by" line.
  Works from the console; full inventories get it dropped at their feet.
- `/pay <player> <amount>`: pay an online player

Confirm menus (pay, listing, buying) are the standard Cyber ones: cancel (red pane) | item | confirm (green pane).

## Configuration

- `config.yml`: shop settings, navigation bars, lore layout and discounts.
- `menus.yml`: the item menu (sell/buy buttons) that opens when a shop item is clicked.
- `sections/`, `shops/`: shop sections and their items (defaults copied on first start).
- `transactions.log`: generated. Every shop purchase and sale.
- `auctions.db`: generated. Listings (items stored as Base64) and offline sale totals.
- `tradetoggles.yml`: generated. Players with trade requests turned off.
- `moneynotes.yml`: generated. Redeemed money note IDs.
- `Settings.java`: fixed settings (trade countdown, auction expiry, price limits, listing limits).
- `Messages.java`: all text, menu items, colours (#3B82F6) and sounds.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberEconomy-1.0.jar`. CyberEconomy uses CyberMastery for the sell
bonus, so run `mvn install` in CyberMastery first. CyberSurvival uses CyberEconomy for its `/settings` toggle, so run
`mvn install` here before building CyberSurvival.

## Authors

SBPro, with Claude. Shop based on EconomyShopGUI.
