package me.sbpro.cybereconomyplus.auction;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomyplus.CyberEconomyPlus;
import me.sbpro.cybereconomyplus.Messages;
import me.sbpro.cybereconomyplus.Settings;
import me.sbpro.cybereconomyplus.util.ConfirmMenu;
import me.sbpro.cybereconomyplus.util.MenuItems;
import me.sbpro.cybereconomyplus.util.MoneyFormat;

public final class AuctionCommand implements CommandExecutor, TabCompleter {

    private final CyberEconomyPlus plugin;

    public AuctionCommand(CyberEconomyPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }
        if (!player.hasPermission("cyber.auction")) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        AuctionManager auctions = plugin.auctions();
        AuctionSession session = auctions.session(player);

        // /ah
        if (args.length == 0) {
            session.search = "";
            session.page = 0;
            AuctionBrowseHolder.open(auctions, player);
            return true;
        }

        // /ah sell <price>
        if (args[0].equalsIgnoreCase("sell")) {
            sell(player, args);
            return true;
        }

        // /ah <item>
        session.search = String.join(" ", args);
        session.page = 0;
        AuctionBrowseHolder.open(auctions, player);
        return true;
    }

    private void sell(Player player, String[] args) {
        if (!player.hasPermission("cyber.auction.sell")) {
            player.sendMessage(Messages.NO_PERMISSION);
            return;
        }
        if (args.length < 2) {
            player.sendMessage(Messages.AUCTION_SELL_USAGE);
            return;
        }

        ItemStack item = player.getInventory().getItemInMainHand();
        if (item.getType().isAir()) {
            fail(player, Messages.AUCTION_HOLD_ITEM);
            return;
        }

        Double price = MoneyFormat.parse(args[1]);
        if (price == null) {
            fail(player, Messages.AUCTION_INVALID_PRICE);
            return;
        }

        if (price < Settings.AUCTION_MIN_PRICE) {
            fail(player, Messages.auctionPriceTooLow(Settings.AUCTION_MIN_PRICE));
            return;
        }
        if (price > Settings.AUCTION_MAX_PRICE) {
            fail(player, Messages.auctionPriceTooHigh(Settings.AUCTION_MAX_PRICE));
            return;
        }

        if (!underListingLimit(player)) return;

        // Confirm first; the item stays in the player's hand until they confirm
        int heldSlot = player.getInventory().getHeldItemSlot();
        ItemStack snapshot = item.clone();
        double finalPrice = price;

        ConfirmMenu.open(player,
                Messages.auctionListConfirmTitle(),
                MenuItems.withExtraLore(snapshot, Messages.auctionListPreviewLore(finalPrice)),
                Messages.auctionListConfirmLore(finalPrice),
                Messages.CONFIRM_MENU_CANCEL_LORE,
                () -> {
                    player.closeInventory();
                    list(player, heldSlot, snapshot, finalPrice);
                },
                () -> {
                    player.closeInventory();
                    player.sendMessage(Messages.AUCTION_LIST_CANCELLED);
                });
    }

    /** Confirmed: lists the item if it's still the same stack in the same slot. */
    private void list(Player player, int heldSlot, ItemStack snapshot, double price) {
        ItemStack current = player.getInventory().getItem(heldSlot);
        if (current == null || !current.equals(snapshot)) {
            fail(player, Messages.AUCTION_ITEM_CHANGED);
            return;
        }
        if (!underListingLimit(player)) return;

        // Only take the item once the listing is saved
        if (!plugin.auctions().create(player, snapshot, price)) {
            fail(player, Messages.AUCTION_LIST_FAILED);
            return;
        }
        player.getInventory().setItem(heldSlot, null);

        player.sendMessage(Messages.auctionListed(snapshot, price));
        player.playSound(Messages.SOUND_SUCCESS);
    }

    private boolean underListingLimit(Player player) {
        int limit = AuctionManager.listingLimit(player);
        if (plugin.auctions().activeCount(player.getUniqueId()) < limit) return true;

        fail(player, Messages.auctionMaxListings(limit));
        return false;
    }

    private static void fail(Player player, net.kyori.adventure.text.Component message) {
        player.sendMessage(message);
        player.playSound(Messages.SOUND_ERROR);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length != 1) return List.of();

        List<String> options = new ArrayList<>();
        options.add("sell");
        options.addAll(plugin.auctions().listedMaterialNames());

        String typed = args[0].toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.startsWith(typed)).toList();
    }
}
