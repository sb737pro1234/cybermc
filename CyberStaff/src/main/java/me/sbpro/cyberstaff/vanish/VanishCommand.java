package me.sbpro.cyberstaff.vanish;

import me.sbpro.cyberstaff.Messages;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class VanishCommand implements CommandExecutor, TabCompleter {

    private final VanishManager vanish;
    private final VanishMenu menu;

    public VanishCommand(VanishManager vanish, VanishMenu menu) {
        this.vanish = vanish;
        this.menu = menu;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!sender.hasPermission(VanishManager.PERMISSION_MODERATOR)) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        // /vanish -> opens the vanish menu
        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Messages.VANISH_USAGE);
                return true;
            }
            menu.open(player);
            return true;
        }

        // /vanish list (not tab-completed)
        if (args[0].equalsIgnoreCase("list")) {
            List<String> names = new ArrayList<>();
            for (Player target : vanish.vanishedPlayers()) {
                if (!(sender instanceof Player viewer) || vanish.canSee(viewer, target)) {
                    names.add(target.getName());
                }
            }
            sender.sendMessage(Messages.vanishList(names));
            return true;
        }

        // /vanish <player>
        if (!sender.hasPermission(VanishManager.PERMISSION_ADMIN)) {
            sender.sendMessage(Messages.VANISH_OTHERS_NO_PERMISSION);
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            sender.sendMessage(Messages.PLAYER_NOT_ONLINE);
            return true;
        }

        if (vanish.isLocked(target)) {
            sender.sendMessage(Messages.VANISH_LOCKED_STAFF_MODE);
            return true;
        }

        if (vanish.isVanished(target)) {
            vanish.unvanish(target);
            target.sendMessage(Messages.VANISH_DISABLED);
        } else {
            vanish.vanish(target);
            target.sendMessage(Messages.VANISH_ENABLED);
        }

        if (!sender.equals(target)) {
            sender.sendMessage(Messages.vanishToggledOther(target.getName(), vanish.isVanished(target)));
        }
        return true;
    }

    /** Only player names, and only for admins (who can vanish others). */
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {

        if (args.length != 1 || !sender.hasPermission(VanishManager.PERMISSION_ADMIN)) {
            return List.of();
        }

        String input = args[0].toLowerCase(Locale.ROOT);

        return Bukkit.getOnlinePlayers().stream()
                .filter(online -> !(sender instanceof Player viewer) || viewer.canSee(online))
                .map(Player::getName)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(input))
                .sorted()
                .toList();
    }
}
