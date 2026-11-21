# CyberEconomyPlus

CyberEconomyPlus is a Paper 26.2 economy add-on for the Cyber network with three parts: **trading**, an
**auction house** and **money notes**. Everything uses the server's Vault economy (Vault is required).

There is no config file: settings are fixed in `Settings.java` and match the old AxTrade and DonutAuction configs.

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

- `/trade <player>`, `/trade accept <player>`, `/trade deny <player>`
- `/ah` (aliases `/auction`, `/auctionhouse`), `/ah <item>`, `/ah sell <price>`
- `/withdraw <amount>` (alias `/withdrawmoney`)
- `/pay <player> <amount>`: pays an online player after a confirm menu (amounts like `500`, `2.5k`)

Confirm menus (pay, listing, buying) are the standard Cyber ones: cancel (red pane) | item | confirm (green pane).

Permissions (default: everyone): `cyber.trade`, `cyber.auction`, `cyber.auction.sell`, `cyber.withdraw`, `cyber.pay`.
Listing limits (default: nobody): `cyber.auction.listings.18`, `.27`, `.36`, `.45`.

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
