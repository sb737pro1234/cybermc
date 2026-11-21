package me.sbpro.cybereconomyplus.auction;

import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import me.sbpro.cybereconomyplus.CyberEconomyPlus;
import me.sbpro.cybereconomyplus.Messages;
import me.sbpro.cybereconomyplus.util.AnvilInput;
import me.sbpro.cybereconomyplus.util.ConfirmMenu;
import me.sbpro.cybereconomyplus.util.MenuItems;

public final class AuctionListener implements Listener {

    private final CyberEconomyPlus plugin;

    public AuctionListener(CyberEconomyPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof AuctionMenu menu)) return;

        // Nothing in auction menus (or your own inventory while one is open) can be moved
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getClickedInventory() != event.getView().getTopInventory()) return;

        int slot = event.getSlot();
        AuctionManager auctions = plugin.auctions();

        // /ah browse menu
        if (menu instanceof AuctionBrowseHolder browse) {
            clickBrowse(player, browse, slot, event.isRightClick(), auctions);
            return;
        }

        // Your Items
        if (menu instanceof AuctionItemsHolder items) {
            UUID id = items.listingAt(slot);
            if (id != null) {
                auctions.takeBack(player, id);
                items.render();
                return;
            }

            AuctionSession session = items.session();
            if (slot == AuctionItemsHolder.BACK_SLOT) {
                player.playSound(Messages.SOUND_CLICK);
                AuctionBrowseHolder.open(auctions, player);
            } else if (slot == AuctionItemsHolder.PREVIOUS_SLOT && session.itemsPage > 0) {
                session.itemsPage--;
                player.playSound(Messages.SOUND_CLICK);
                items.render();
            } else if (slot == AuctionItemsHolder.NEXT_SLOT && session.itemsPage < items.pages() - 1) {
                session.itemsPage++;
                player.playSound(Messages.SOUND_CLICK);
                items.render();
            }
        }
    }

    private void clickBrowse(Player player, AuctionBrowseHolder browse, int slot, boolean rightClick, AuctionManager auctions) {
        // Clicked a listing: open the confirm menu
        UUID id = browse.listingAt(slot);
        if (id != null) {
            AuctionListing listing = auctions.listing(id);
            if (listing == null || !listing.isActive(System.currentTimeMillis())) {
                player.sendMessage(Messages.AUCTION_GONE);
                player.playSound(Messages.SOUND_ERROR);
                browse.render();
                return;
            }
            if (listing.seller().equals(player.getUniqueId())) {
                player.sendMessage(Messages.AUCTION_OWN);
                player.playSound(Messages.SOUND_ERROR);
                return;
            }
            player.playSound(Messages.SOUND_CLICK);
            openBuyConfirm(player, listing, auctions);
            return;
        }

        AuctionSession session = browse.session();
        switch (slot) {
            case AuctionBrowseHolder.PREVIOUS_SLOT -> {
                if (session.page <= 0) return;
                session.page--;
            }
            case AuctionBrowseHolder.NEXT_SLOT -> {
                if (session.page >= browse.pages() - 1) return;
                session.page++;
            }
            case AuctionBrowseHolder.SORT_SLOT -> {
                session.sort = session.sort.next();
                session.page = 0;
            }
            case AuctionBrowseHolder.FILTER_SLOT -> {
                session.category = rightClick ? session.category.previous() : session.category.next();
                session.page = 0;
            }
            case AuctionBrowseHolder.INFO_SLOT -> {
                player.playSound(Messages.SOUND_CLICK);
                browse.render();
                return;
            }
            case AuctionBrowseHolder.SEARCH_SLOT -> {
                if (!rightClick) {
                    promptSearch(player, session, auctions);
                    return;
                }
                session.search = "";
                session.page = 0;
            }
            case AuctionBrowseHolder.ITEMS_SLOT -> {
                player.playSound(Messages.SOUND_CLICK);
                AuctionItemsHolder.open(auctions, player);
                return;
            }
            default -> {
                return;
            }
        }

        // Page, sort, filter or search changed: reopen so the title's page count is right
        player.playSound(Messages.SOUND_CLICK);
        AuctionBrowseHolder.open(auctions, player);
    }

    /** Confirm purchase: buying, or cancelling, goes back to the auction house. */
    private static void openBuyConfirm(Player player, AuctionListing listing, AuctionManager auctions) {
        long timeLeft = listing.expiresAt() - System.currentTimeMillis();
        ConfirmMenu.open(player,
                Messages.auctionConfirmTitle(),
                MenuItems.withExtraLore(listing.item(),
                        Messages.auctionListingLore(listing.price(), listing.sellerName(), timeLeft, false)),
                Messages.auctionConfirmLore(listing.price()),
                Messages.auctionCancelLore(),
                () -> {
                    auctions.buy(player, listing.id());
                    AuctionBrowseHolder.open(auctions, player);
                },
                () -> {
                    player.playSound(Messages.SOUND_CLICK);
                    AuctionBrowseHolder.open(auctions, player);
                });
    }

    /** Search box: an anvil menu. Searching or closing it goes back to the auction house. */
    private void promptSearch(Player player, AuctionSession session, AuctionManager auctions) {
        player.playSound(Messages.SOUND_CLICK);
        AnvilInput.open(plugin, player,
                Messages.AUCTION_SEARCH_TITLE,
                Messages.AUCTION_SEARCH_ICON,
                session.search.isEmpty() ? Messages.AUCTION_SEARCH_PLACEHOLDER : session.search,
                text -> {
                    session.search = text;
                    session.page = 0;
                    AuctionBrowseHolder.open(auctions, player);
                },
                () -> {
                    if (player.isOnline()) AuctionBrowseHolder.open(auctions, player);
                });
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getInventory().getHolder(false) instanceof AuctionMenu) event.setCancelled(true);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) plugin.auctions().join(player);
        }, 60L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.auctions().quit(event.getPlayer());
    }
}
