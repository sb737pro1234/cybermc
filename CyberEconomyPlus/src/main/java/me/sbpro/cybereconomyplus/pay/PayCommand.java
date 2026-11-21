package me.sbpro.cybereconomyplus.pay;

import java.util.List;
import java.util.Locale;

import net.kyori.adventure.text.Component;
import net.milkbowl.vault.economy.Economy;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cybereconomyplus.CyberEconomyPlus;
import me.sbpro.cybereconomyplus.Messages;
import me.sbpro.cybereconomyplus.util.MoneyFormat;

/** /pay <player> <amount>: pays an online player through Vault. */
public final class PayCommand implements CommandExecutor, TabCompleter {

    private final CyberEconomyPlus plugin;

    public PayCommand(CyberEconomyPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }
        if (!player.hasPermission("cyber.pay")) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }
        if (args.length < 2) {
            player.sendMessage(Messages.PAY_USAGE);
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null || !player.canSee(target)) {
            fail(player, Messages.PAY_PLAYER_NOT_FOUND);
            return true;
        }
        if (target.equals(player)) {
            fail(player, Messages.PAY_SELF);
            return true;
        }

        Double amount = MoneyFormat.parse(args[1]);
        if (amount == null) {
            fail(player, Messages.PAY_INVALID_AMOUNT);
            return true;
        }

        Economy economy = plugin.economy();
        double balance = economy.getBalance(player);
        if (balance < amount) {
            fail(player, Messages.payNotEnough(balance, amount));
            return true;
        }

        if (!economy.withdrawPlayer(player, amount).transactionSuccess()) {
            fail(player, Messages.PAY_FAILED);
            return true;
        }
        if (!economy.depositPlayer(target, amount).transactionSuccess()) {
            economy.depositPlayer(player, amount);
            fail(player, Messages.PAY_FAILED);
            return true;
        }

        player.sendMessage(Messages.paySent(target.getName(), amount));
        target.sendMessage(Messages.payReceived(player.getName(), amount));
        target.playSound(Messages.SOUND_MONEY);
        return true;
    }

    private static void fail(Player player, Component message) {
        player.sendMessage(message);
        player.playSound(Messages.SOUND_ERROR);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player player)) return List.of();

        if (args.length == 1) {
            String typed = args[0].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .filter(online -> online != player && player.canSee(online))
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(typed))
                    .toList();
        }
        return args.length == 2 ? List.of("100", "1k", "10k") : List.of();
    }
}
