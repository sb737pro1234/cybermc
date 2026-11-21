package me.sbpro.cybereconomyplus.trade;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cybereconomyplus.CyberEconomyPlus;
import me.sbpro.cybereconomyplus.Messages;

public final class TradeCommand implements CommandExecutor, TabCompleter {

    private final CyberEconomyPlus plugin;

    public TradeCommand(CyberEconomyPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }
        if (!player.hasPermission("cyber.trade")) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }
        if (args.length == 0) {
            player.sendMessage(Messages.TRADE_USAGE);
            return true;
        }

        TradeManager trades = plugin.trades();

        switch (args[0].toLowerCase(Locale.ROOT)) {
            // /trade accept <player>
            case "accept" -> {
                Player requester = target(player, args);
                if (requester != null) trades.accept(player, requester);
            }

            // /trade deny <player>
            case "deny" -> {
                Player requester = target(player, args);
                if (requester != null) trades.deny(player, requester);
            }

            // /trade <player>
            default -> {
                Player target = visiblePlayer(player, args[0]);
                if (target == null) {
                    player.sendMessage(Messages.TRADE_PLAYER_NOT_FOUND);
                    player.playSound(Messages.SOUND_ERROR);
                    return true;
                }
                trades.request(player, target);
            }
        }
        return true;
    }

    /** Reads the <player> after accept/deny. */
    private Player target(Player player, String[] args) {
        if (args.length < 2) {
            player.sendMessage(Messages.TRADE_USAGE);
            return null;
        }
        Player target = visiblePlayer(player, args[1]);
        if (target == null) {
            player.sendMessage(Messages.TRADE_PLAYER_NOT_FOUND);
            player.playSound(Messages.SOUND_ERROR);
        }
        return target;
    }

    /** Vanished players count as offline. */
    private static Player visiblePlayer(Player viewer, String name) {
        Player target = Bukkit.getPlayerExact(name);
        return target != null && viewer.canSee(target) ? target : null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player)) return List.of();

        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            options.addAll(List.of("accept", "deny"));
            options.addAll(playerNames(player));
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("accept") || args[0].equalsIgnoreCase("deny"))) {
            options.addAll(playerNames(player));
        }

        String typed = args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(typed)).toList();
    }

    private static List<String> playerNames(Player viewer) {
        return Bukkit.getOnlinePlayers().stream()
                .filter(online -> online != viewer && viewer.canSee(online))
                .map(Player::getName)
                .toList();
    }
}
