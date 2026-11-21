package me.sbpro.cybereconomyplus.withdraw;

import java.util.List;
import java.util.Map;

import net.milkbowl.vault.economy.Economy;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import me.sbpro.cybereconomyplus.CyberEconomyPlus;
import me.sbpro.cybereconomyplus.Messages;
import me.sbpro.cybereconomyplus.Settings;
import me.sbpro.cybereconomyplus.util.MoneyFormat;

public final class WithdrawCommand implements CommandExecutor, TabCompleter {

    private final CyberEconomyPlus plugin;

    public WithdrawCommand(CyberEconomyPlus plugin) {
        this.plugin = plugin;
    }

    // /withdraw <amount>
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }
        if (!player.hasPermission("cyber.withdraw")) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }
        if (args.length < 1) {
            player.sendMessage(Messages.WITHDRAW_USAGE);
            return true;
        }

        Double amount = MoneyFormat.parse(args[0]);
        if (amount == null) {
            fail(player, Messages.WITHDRAW_INVALID_AMOUNT);
            return true;
        }

        if (amount < Settings.WITHDRAW_MIN_AMOUNT) {
            fail(player, Messages.withdrawTooLow(Settings.WITHDRAW_MIN_AMOUNT));
            return true;
        }

        Economy economy = plugin.economy();
        double balance = economy.getBalance(player);
        if (balance < amount) {
            fail(player, Messages.withdrawNotEnough(balance, amount));
            return true;
        }

        if (player.getInventory().firstEmpty() == -1) {
            fail(player, Messages.WITHDRAW_INVENTORY_FULL);
            return true;
        }

        if (!economy.withdrawPlayer(player, amount).transactionSuccess()) {
            fail(player, Messages.WITHDRAW_FAILED);
            return true;
        }

        ItemStack note = plugin.moneyNotes().create(player, amount);
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(note);

        // Shouldn't happen after the empty-slot check, but refund rather than lose the money
        if (!leftovers.isEmpty()) {
            economy.depositPlayer(player, amount);
            fail(player, Messages.WITHDRAW_INVENTORY_FULL);
            return true;
        }

        player.sendMessage(Messages.withdrawSuccess(amount));
        player.playSound(Messages.SOUND_NOTE);
        return true;
    }

    private static void fail(Player player, net.kyori.adventure.text.Component message) {
        player.sendMessage(message);
        player.playSound(Messages.SOUND_ERROR);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return args.length == 1 ? List.of("100", "1k", "10k") : List.of();
    }
}
