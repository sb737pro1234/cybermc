# CyberEconomyPlus

CyberEconomyPlus is a Paper 26.2 economy add-on for the Cyber network with three parts: **trading**, an
**auction house** and **money notes**. Everything uses the server's Vault economy (Vault is required).

There is no config file: settings are fixed in `Settings.java` and match the old AxTrade and DonutAuction configs.

## Trade

`/trade <player>` sends a request with clickable **[ACCEPT]** / **[DENY]** buttons. If they already sent you one,
it opens the trade straight away. Requests expire after 120 seconds. There is no distance limit, and players in
spectator mode can't trade. Players can turn trade requests off in CyberSurvival's `/settings` (General).

- **Menu:** each player sees their own offer on the left (20 slots, normal item moving and shift-click) and a
  read-only copy of their partner's offer on the right, split by a blue divider.
- **Money:** click the gold ingot and type an amount in chat (`500`, `2.5k`, `1m`; `0` removes it, `cancel` goes back).
  Trade amounts are shown raw (no thousands separators).
- **Full inventories:** you can't fill more offer slots than your partner has empty inventory slots.
- **Accepting:** both players accept, then a 5 second countdown runs (shown as the accept item's amount). Any change
  to either offer cancels both accepts.
- **Completing:** money is checked and moved through Vault first; if either player no longer has it, the trade fails
  and items are returned. Only a short "trade complete" message is sent (no summary).
- **Cancelling:** closing the menu, leaving, moving, interacting or running a command (after the first second)
  cancels the trade and returns everyone's items. Open trades are cancelled when the server stops.

## Auction house

Messages use the **AUCTION** prefix.

- `/ah` opens the browser: 45 listings per page, sort (recently listed, ending soon, lowest/highest price), category
  filter (left/right-click to cycle), search, refresh and **Your Items**.
- `/ah <item>` opens the browser searching for that item (matches item names and custom names).
- `/ah sell <price>` lists the whole stack in your main hand ($1 to $1,000,000,000,000, up to 10 active listings).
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

- `/trade <player>`, `/trade accept <player>`, `/trade deny <player>`
- `/ah` (aliases `/auction`, `/auctionhouse`), `/ah <item>`, `/ah sell <price>`
- `/withdraw <amount>` (alias `/withdrawmoney`)
- `/pay <player> <amount>`: pays an online player (amounts like `500`, `2.5k`)

Permissions (default: everyone): `cyber.trade`, `cyber.auction`, `cyber.auction.sell`, `cyber.withdraw`, `cyber.pay`

## Files

- `auctions.db`: generated. Listings (items stored as Base64) and offline sale totals.
- `tradetoggles.yml`: generated. Players with trade requests turned off.
- `moneynotes.yml`: generated. Redeemed money note ids.
- `Settings.java`: fixed settings (countdown, expiry, prices, limits).
- `Messages.java`: all text, menu items, colours (#3B82F6) and sounds.

## Building

Use Java 25 and Maven:

`mvn clean package`

The compiled plugin will be created as `target/CyberEconomyPlus-1.0.jar`. CyberSurvival uses CyberEconomyPlus for its
`/settings` toggle, so run `mvn install` here before building CyberSurvival.

## Authors

SBPro, with Claude.
