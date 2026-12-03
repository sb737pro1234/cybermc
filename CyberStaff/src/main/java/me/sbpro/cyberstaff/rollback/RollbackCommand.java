package me.sbpro.cyberstaff.rollback;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.rollback.menu.RollbackMenus;
import me.sbpro.cyberstaff.rollback.menu.RollbackTarget;
import me.sbpro.cyberstaff.util.PlayerLookup;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * /inventoryrollback (/ir, /rollbackinventory)
 *
 *   /ir                              -> the player list
 *   /ir <player>                     -> that player's backups (works offline)
 *   /ir forcebackup <player|all>     -> save a backup now
 *   /ir reload                       -> reload rollback.yml
 */
public final class RollbackCommand implements CommandExecutor, TabCompleter {

    private static final String PERMISSION_RELOAD = "cyber.staff.rollback.reload";

    private final CyberStaff plugin;
    private final RollbackManager manager;
    private final RollbackMenus menus;

    public RollbackCommand(CyberStaff plugin, RollbackManager manager, RollbackMenus menus) {
        this.plugin = plugin;
        this.manager = manager;
        this.menus = menus;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("forcebackup")) {
            forceBackup(sender, args);
            return true;
        }
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission(PERMISSION_RELOAD)) {
                sender.sendMessage(Messages.NO_PERMISSION);
                return true;
            }
            manager.config().reload();
            sender.sendMessage(Messages.ROLLBACK_RELOADED);
            return true;
        }

        if (!(sender instanceof Player viewer)) {
            sender.sendMessage(args.length == 0 ? Messages.PLAYER_ONLY : Messages.ROLLBACK_USAGE);
            return true;
        }
        if (!viewer.hasPermission(RollbackMenus.PERMISSION)) {
            viewer.sendMessage(Messages.NO_PERMISSION);
            return true;
        }
        if (args.length == 0) {
            menus.openPlayers(viewer, 0, null);
            return true;
        }
        if (args.length != 1) {
            viewer.sendMessage(Messages.ROLLBACK_USAGE);
            return true;
        }

        PlayerLookup.find(plugin, args[0]).whenComplete((result, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!viewer.isOnline()) {
                return;
            }
            if (throwable != null || result == null || !result.found()) {
                viewer.sendMessage(Messages.PLAYER_NOT_FOUND);
                return;
            }
            menus.openTypes(viewer, new RollbackTarget(result.uuid(), result.name(), null));
        }));
        return true;
    }

    private void forceBackup(CommandSender sender, String[] args) {
        if (!sender.hasPermission(RollbackMenus.PERMISSION_FORCE)) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return;
        }
        if (args.length != 2) {
            sender.sendMessage(Messages.ROLLBACK_FORCE_USAGE);
            return;
        }

        if (args[1].equalsIgnoreCase("all")) {
            List<CompletableFuture<Void>> saves = new ArrayList<>();
            for (Player player : Bukkit.getOnlinePlayers()) {
                CompletableFuture<Void> save = manager.save(player, LogType.FORCE, null);
                if (save != null) {
                    saves.add(save);
                }
            }
            CompletableFuture.allOf(saves.toArray(CompletableFuture[]::new)).whenComplete((ignored, throwable) ->
                    Bukkit.getScheduler().runTask(plugin, () -> sender.sendMessage(throwable == null
                            ? Messages.ROLLBACK_FORCE_SAVED_ALL
                            : Messages.rollbackForceFailed("every player"))));
            return;
        }

        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null || (sender instanceof Player viewer && !viewer.canSee(target))) {
            sender.sendMessage(Messages.PLAYER_NOT_ONLINE);
            return;
        }
        CompletableFuture<Void> save = manager.save(target, LogType.FORCE, null);
        if (save == null) {
            sender.sendMessage(Messages.rollbackForceSkipped(target.getName()));
            return;
        }
        String name = target.getName();
        save.whenComplete((ignored, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> sender.sendMessage(
                throwable == null ? Messages.rollbackForceSaved(name) : Messages.rollbackForceFailed(name))));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission(RollbackMenus.PERMISSION) && !sender.hasPermission(RollbackMenus.PERMISSION_FORCE)) {
            return List.of();
        }
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            if (sender.hasPermission(RollbackMenus.PERMISSION_FORCE)) {
                options.add("forcebackup");
            }
            if (sender.hasPermission(PERMISSION_RELOAD)) {
                options.add("reload");
            }
            if (sender.hasPermission(RollbackMenus.PERMISSION)) {
                options.addAll(visibleNames(sender));
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("forcebackup")
                && sender.hasPermission(RollbackMenus.PERMISSION_FORCE)) {
            options.add("all");
            options.addAll(visibleNames(sender));
        }
        String input = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.toLowerCase(Locale.ROOT).startsWith(input)).toList();
    }

    private static List<String> visibleNames(CommandSender sender) {
        return Bukkit.getOnlinePlayers().stream()
                .filter(player -> !(sender instanceof Player viewer) || viewer.canSee(player))
                .map(Player::getName)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }
}
