# CyberEconomy

CyberEconomy is a Paper 26.3 economy add-on for the Cyber network with four parts: a **shop**, **trading**, an
**auction house** and **money notes**. Everything uses the server's Vault economy (Vault is required); shop
sections can use CyberCoins instead.

The shop is set up in `config.yml`, `sections/` and `shops/`. Trading, the auction house and money notes have no
config: their settings are fixed in `Settings.java` and match the old AxTrade and DonutAuction configs.

## Shop

`/shop` (alias `/market`) opens the shop and `/sell` opens the sell menu. Based on EconomyShopGUI 7.3.4, keeping its
config layout (`config.yml`, `/sections/` and `/shops/`) without its extra features. Messages use the **SHOP** prefix.

- **Sections:** `sections/<name>.yml` is the section (slot, title, item, hidden, sub-section, display-item,
  hide-if-no-perms, fill-item, item-layout, nav-bar, economy) and `shops/<name>.yml` (same name and sub
  folder) holds its pages and items. The default shops are the server's old EconomyShopGUI shops (18 sections), converted
  to this layout. Items with `section: <name>` open a sub section, items without buy and sell are display only.
  A section with `commands:` has no items: clicking it runs the commands instead (as the player, or `console: ...`),
  like the CoinShop section that runs `/coinshop`.
- **Items:** material, name (shop only), displayname (the real item name), lore, buy, sell, slot, stack-size,
  enchantments, potiontypes, skullowner, armorcolor, enchantment-glint, instrument, firework options,
  ominous-strength, recipes and `commands` (command items run console commands instead of giving an item,
  `%player%` is the buyer). Prices are for the stack size. No price = not shown, `-1` = disabled.
- **Item menu (menus.yml):** any click on a shop item opens a 3-row menu: sell inventory / sell stack / sell 1
  (columns 1 - 3), the item with a back barrier under it (column 5), buy 1 / buy stack / buy inventory (columns 7 - 9).
  A stack is the item's own stack size and prices are per item. Buttons show the amount and total; sell buttons are
  left out when the item can't be sold (`sell: -1`) and buy buttons when it can't be bought. Clicking without enough
  money or items gives a message and the error sound. Everything is instant except buy inventory, which uses the
  standard confirm menu. The menu stays open after each click. Command items only have buy 1 and buy 64. Results show
  in chat and/or the action bar (`transaction-messages`). Buying and selling both play the XP pickup sound, errors the bass.
- **/sell:** drop items in, everything that matches a shop item is sold when the menu closes and the rest is given
  back. The last slot is a lime pane showing the live total in green; clicking it sells straight away without
  closing. Selling shows `$ <price>`. Renamed and lored items can be sold (config). Shulker contents aren't sold yet.
- **Economies:** Vault, or CyberCoins per section (`economy: CYBERCOINS`). Coin prices round up when buying and down
  when selling.
- **Discounts:** per section (or `all`) in config.yml, given with `cyber.shop.discount.<name>`
  (false by default, even for OPs). Turned off in config.yml for now.
- **Mastery sell bonus:** with CyberMastery installed, each mastery category boosts the sell price of its own items
  (Farming crops, Foraging wood, ...) up to 1.75x, in /shop and /sell. Shown in the item lore (`%sellMultiplier%`,
  `%masteryCategory%` in the `multiplied` sell lore). Rank sell multipliers were removed.
- **Other:** prices abbreviated (5.4k), transactions logged to `transactions.log` and the console, spectators can't use
  the shop, and the main menu and section navigation bars are in config.yml.

Left out on purpose: /sellall, /sellgui, /editshop, /shopgive, shop stands, seasons, item requirements, damaged and
enchanted item selling, transaction limits, Bedrock forms, DiscordSRV, language files, join message and level money.

## Trade

`/trade <player>` sends a request with clickable **[ACCEPT]** / **[DENY]** buttons. If they already sent you one,
it opens the trade straight away. Requests expire after 120 seconds. There is no distance limit, and players in
spectator mode can't trade. Players can turn trade requests off in CyberSurvival's `/settings` (General).

- **Items only:** money can't be added to a trade (use `/pay`).
- **Menu:** each player sees their own offer on the left (20 slots, normal item moving and shift-click) and a
  read-only copy of their partner's offer on the right, split by a blue divider. The bottom row holds your accept
  button and head, and your partner's head and status.
- **Full inventories:** you can't fill more offer slots than your partner has empty inventory slots.
- **Accepting:** both players accept, then a 5 second countdown runs, shown as the amount on both green concretes.
  Any change to either offer cancels both accepts.
- **Completing:** items are swapped. Only a short "trade complete" message is sent (no summary).
- **Cancelling:** closing the menu, leaving, moving, interacting or running a command (after the first second)
  cancels the trade and returns everyone's items. Open trades are cancelled when the server stops.

## Auction house

Messages use the **AUCTION** prefix.

- `/ah` opens the browser: 45 listings per page, sort (recently listed, ending soon, lowest/highest price), category
  filter (left/right-click to cycle), search (typed in an anvil menu, like CyberHomes' rename), refresh and
  **Your Items**.
- `/ah <item>` opens the browser searching for that item (matches item names and custom names).
- `/ah sell <price>` lists the whole stack in your main hand ($1 to $1,000,000,000,000) after a confirm menu. The item
  must still be in the same slot when you confirm.
- **Listing limits:** 9 active listings by default; `cyber.auction.listings.18` / `.27` / `.36` / `.45` raise it
  (Knight 18, Lord 27, King 36, Cyber 45, give these in LuckPerms). In **Your Items**, empty slots you can still
  use are gray glass panes and slots past your limit are red glass panes.
- Clicking a listing opens a confirm menu. Buying pays the seller straight away; offline sellers get a summary when
  they next join.
- Listings expire after 7 days (checked every 60 seconds). Expired items stay in **Your Items** until reclaimed;
  active listings can be cancelled there too.
- Stored in SQLite (`auctions.db`). Every change is saved before items or money move.

## Withdraw

`/withdraw <amount>` turns money into a **Money Note** (paper). Right-click it to redeem. Works like CyberCoins bank
notes: every note has a unique id and used ids are saved to `moneynotes.yml` before the money is given, so copies
only work once. Money notes can't be used in crafting.

## Commands

- `/shop` (alias `/market`), `/shop <section>`, `/shop <section> <player>` (`cyber.shop.others`)
- `/sell`
- `/worth [item]` (`cyber.worth`): buy and sell price of the item in your hand or the named item ("Unsellable" if it can't be sold)
- `/cybereconomy reload` (`cyber.economy.reload`): reloads config.yml and the shop sections
- `/trade <player>`, `/trade accept <player>`, `/trade deny <player>`
- `/ah` (aliases `/auction`, `/auctionhouse`), `/ah <item>`, `/ah sell <price>`
- `/withdraw <amount>` (alias `/withdrawmoney`)
- `/banknote give <amount> [player]` (`cyber.banknote.give`, OP): gives a money note without taking money and without
  a "Withdrawn by" line, for crate rewards. Works from the console; full inventories get it dropped at their feet.
- `/pay <player> <amount>`: pays an online player after a confirm menu (amounts like `500`, `2.5k`)

Confirm menus (pay, listing, buying) are the standard Cyber ones: cancel (red pane) | item | confirm (green pane).

Permissions (default: everyone): `cyber.shop`, `cyber.shop.section.<section>`, `cyber.sell`, `cyber.trade`,
`cyber.auction`, `cyber.auction.sell`, `cyber.withdraw`, `cyber.pay`. OP: `cyber.shop.others`, `cyber.shop.itemindexes`,
`cyber.economy.reload`.
Listing limits (default: nobody): `cyber.auction.listings.18`, `.27`, `.36`, `.45`.

## Files

- `config.yml`: shop settings, navigation bars, lore layout and discounts.
- `menus.yml`: the item menu (sell/buy buttons) that opens when a shop item is clicked.
- `sections/`, `shops/`: shop sections and their items (defaults copied on first start).
- `transactions.log`: generated. Every shop purchase and sale.
- `auctions.db`: generated. Listings (items stored as Base64) and offline sale totals.
- `tradetoggles.yml`: generated. Players with trade requests turned off.
- `moneynotes.yml`: generated. Redeemed money note ids.
- `Settings.java`: fixed settings (countdown, expiry, prices, limits).
- `Messages.java`: all text, menu items, colours (#3B82F6) and sounds.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberEconomy-1.0.jar`. CyberSurvival uses CyberEconomy for its
`/settings` toggle, so run `mvn install` here before building CyberSurvival.

## Authors

SBPro, with Claude.
