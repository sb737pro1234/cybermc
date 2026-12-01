package me.sbpro.cyberstaff.freeze;

import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.staffmode.StaffModeManager;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /freeze <player>  - toggles a player's freeze.
 * /freeze @a        - same as /freezeall.
 * /freezeall        - freezes everyone online (including you); if everyone is already frozen, unfreezes everyone.
 */
public final class FreezeCommand implements CommandExecutor, TabCompleter {

    private static final String ALL_SELECTOR = "@a";

    private final FreezeManager freeze;
    private final StaffModeManager staffMode;

    public FreezeCommand(FreezeManager freeze, StaffModeManager staffMode) {
        this.freeze = freeze;
        this.staffMode = staffMode;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!sender.hasPermission(FreezeManager.PERMISSION)) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        if (!staffMode.require(sender)) {
            return true;
        }

        boolean all = command.getName().equalsIgnoreCase("freezeall")
                || (args.length == 1 && args[0].equalsIgnoreCase(ALL_SELECTOR));

        if (all) {
            freezeAll(sender);
            return true;
        }

        if (args.length != 1) {
            sender.sendMessage(Messages.FREEZE_USAGE);
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            sender.sendMessage(Messages.PLAYER_NOT_ONLINE);
            return true;
        }

        String staffName = sender.getName();

        if (freeze.isFrozen(target)) {
            freeze.unfreeze(target);
            target.sendMessage(Messages.unfrozenBy(staffName));
            if (!sender.equals(target)) {
                sender.sendMessage(Messages.freezeToggled(target.getName(), false));
            }
        } else {
            freeze.freeze(target, staffName);
            if (!sender.equals(target)) {
                sender.sendMessage(Messages.freezeToggled(target.getName(), true));
            }
        }
        return true;
    }

    private void freezeAll(CommandSender sender) {

        if (!sender.hasPermission(FreezeManager.PERMISSION_ALL)) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return;
        }

        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        boolean everyoneFrozen = !online.isEmpty() && online.stream().allMatch(freeze::isFrozen);
        String staffName = sender.getName();

        if (everyoneFrozen) {
            for (Player player : online) {
                freeze.unfreeze(player);
                player.sendMessage(Messages.unfrozenBy(staffName));
            }
            if (!(sender instanceof Player)) {
                sender.sendMessage(Messages.freezeAllToggled(online.size(), false));
            }
            return;
        }

        int count = 0;
        for (Player player : online) {
            if (!freeze.isFrozen(player)) {
                freeze.freeze(player, staffName);
                count++;
            }
        }
        sender.sendMessage(Messages.freezeAllToggled(count, true));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {

        if (command.getName().equalsIgnoreCase("freezeall")
                || args.length != 1
                || !sender.hasPermission(FreezeManager.PERMISSION)) {
            return List.of();
        }

        String input = args[0].toLowerCase(Locale.ROOT);
        List<String> options = new ArrayList<>();

        if (sender.hasPermission(FreezeManager.PERMISSION_ALL) && ALL_SELECTOR.startsWith(input)) {
            options.add(ALL_SELECTOR);
        }

        Bukkit.getOnlinePlayers().stream()
                .filter(online -> !(sender instanceof Player viewer) || viewer.canSee(online))
                .map(Player::getName)
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(input))
                .sorted()
                .forEach(options::add);

        return options;
    }
}
