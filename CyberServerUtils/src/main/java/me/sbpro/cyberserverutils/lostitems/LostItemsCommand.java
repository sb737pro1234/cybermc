package me.sbpro.cyberserverutils.lostitems;

import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;

public final class LostItemsCommand implements CommandExecutor, TabCompleter {

    private final CyberServerUtils plugin;

    public LostItemsCommand(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        if (!plugin.lostItems().enabled()) {
            player.sendMessage(Messages.LOST_ITEMS_DISABLED);
            return true;
        }

        // /lostitems
        if (args.length == 0) {
            open(player, 0, null, null);
            return true;
        }

        // /lostitems <player>
        if (args.length == 1) {
            OfflinePlayer target = Bukkit.getOfflinePlayerIfCached(args[0]);
            if (target == null) {
                player.sendMessage(Messages.playerNotFound(args[0]));
                return true;
            }
            open(player, 0, target.getUniqueId(), target.getName() != null ? target.getName() : args[0]);
            return true;
        }

        player.sendMessage(Messages.usageLostItems(label));
        return true;
    }

    /** Opens (or refreshes) the menu with the current items. */
    public static void open(Player player, int page, UUID filter, String filterName) {
        CyberServerUtils plugin = CyberServerUtils.getPlugin(CyberServerUtils.class);
        LostItemStore store = plugin.lostItems();
        player.openInventory(new LostItemsMenuHolder(store.list(filter), page, filter, filterName, store.keepMinutes()).getInventory());
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1) {
            String input = args[0].toLowerCase();
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(input))
                    .toList();
        }
        return List.of();
    }
}
