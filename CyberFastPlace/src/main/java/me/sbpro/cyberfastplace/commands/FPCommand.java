package me.sbpro.cyberfastplace.commands;

import me.sbpro.cyberfastplace.Messages;
import me.sbpro.cyberfastplace.manager.FastPlaceManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * /fp            -> turn fastplace off
 * /fp <amount>   -> turn it on, up to the player's tier (cyber.fastplace.use.16/32/64/128; plain .use = 16)
 */
public final class FPCommand implements CommandExecutor {

    private static final int[] TIERS = {16, 32, 64, 128};

    private final FastPlaceManager manager;

    public FPCommand(FastPlaceManager manager) {
        this.manager = manager;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        if (args.length == 0) {
            manager.disable(player.getUniqueId());
            player.sendMessage(Messages.FASTPLACE_DISABLED);
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[0]);
        } catch (NumberFormatException exception) {
            player.sendMessage(Messages.USAGE);
            return true;
        }

        int max = maxAmount(player);
        if (max <= 0) {
            player.sendMessage(Messages.NO_PERMISSION);
            return true;
        }
        if (amount < 1 || amount > max) {
            player.sendMessage(Messages.usageMax(max));
            return true;
        }

        manager.enable(player.getUniqueId(), amount);
        player.sendMessage(Messages.fastplaceEnabled(amount));
        return true;
    }

    /** The highest tier they have, 16 for plain cyber.fastplace.use, otherwise 0. */
    private static int maxAmount(Player player) {
        for (int i = TIERS.length - 1; i >= 0; i--) {
            if (player.hasPermission("cyber.fastplace.use." + TIERS[i])) {
                return TIERS[i];
            }
        }
        return player.hasPermission("cyber.fastplace.use") ? 16 : 0;
    }
}
