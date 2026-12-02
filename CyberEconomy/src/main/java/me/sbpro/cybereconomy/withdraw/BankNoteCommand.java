package me.sbpro.cybereconomy.withdraw;

import java.util.List;
import java.util.Locale;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cybereconomy.CyberEconomy;
import me.sbpro.cybereconomy.Messages;
import me.sbpro.cybereconomy.util.MenuItems;
import me.sbpro.cybereconomy.util.MoneyFormat;

/**
 * /banknote give <amount> [player]: creates a money note out of nothing (no money is taken) without a
 * "Withdrawn by" line, for crate rewards etc. Works from the console. Full inventories get it dropped at their feet.
 */
public final class BankNoteCommand implements CommandExecutor, TabCompleter {

    public static final String PERMISSION = "cyber.banknote.give";

    private final CyberEconomy plugin;

    public BankNoteCommand(CyberEconomy plugin) {
        this.plugin = plugin;
    }

    // /banknote give <amount> [player]
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(PERMISSION)) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }
        if (args.length < 2 || !args[0].equalsIgnoreCase("give")) {
            sender.sendMessage(Messages.BANKNOTE_USAGE);
            return true;
        }

        Double amount = MoneyFormat.parse(args[1]);
        if (amount == null) {
            sender.sendMessage(Messages.WITHDRAW_INVALID_AMOUNT);
            return true;
        }

        Player target;
        if (args.length >= 3) {
            target = Bukkit.getPlayerExact(args[2]);
            if (target == null) {
                sender.sendMessage(Messages.BANKNOTE_PLAYER_NOT_FOUND);
                return true;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            sender.sendMessage(Messages.BANKNOTE_USAGE);
            return true;
        }

        MenuItems.giveOrDrop(target, plugin.moneyNotes().createGiven(amount));
        sender.sendMessage(Messages.banknoteGiven(amount, target.getName()));
        plugin.getLogger().info(sender.getName() + " gave " + target.getName() + " a money note worth " + MoneyFormat.format(amount));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(PERMISSION)) return List.of();

        if (args.length == 1) {
            return "give".startsWith(args[0].toLowerCase(Locale.ROOT)) ? List.of("give") : List.of();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            return List.of("1000", "10k", "100k", "1m").stream().filter(value -> value.startsWith(args[1])).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            String typed = args[2].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(typed))
                    .toList();
        }
        return List.of();
    }
}
