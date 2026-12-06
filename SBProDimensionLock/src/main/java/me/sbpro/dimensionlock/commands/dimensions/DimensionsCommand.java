package me.sbpro.dimensionlock.commands.dimensions;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.dimensionlock.Messages;
import me.sbpro.dimensionlock.Permissions;
import me.sbpro.dimensionlock.SBProDimensionLock;
import me.sbpro.dimensionlock.dimension.Dimension;
import me.sbpro.dimensionlock.dimension.DimensionManager;
import me.sbpro.dimensionlock.menu.AdminMenu;

public final class DimensionsCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("admin", "lock", "unlock", "bossbars");

    private final SBProDimensionLock plugin;

    public DimensionsCommand(SBProDimensionLock plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        DimensionManager dimensions = plugin.dimensions();

        // /dimensions
        if (args.length == 0) {
            sender.sendMessage(Messages.STATUS_HEADER);
            for (Dimension dimension : Dimension.values()) {
                sender.sendMessage(Messages.statusLine(dimension, dimensions.isLocked(dimension), dimensions.unlockAt(dimension)));
            }
            return true;
        }

        if (!sender.hasPermission(Permissions.ADMIN)) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            // /dimensions admin
            case "admin" -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(Messages.PLAYER_ONLY);
                    return true;
                }
                new AdminMenu(plugin).open(player);
            }

            // /dimensions lock <dimension>
            case "lock" -> {
                Dimension dimension = dimensionArg(sender, args, "/dimensions lock <overworld|nether|end>");
                if (dimension == null) return true;

                sender.sendMessage(dimensions.lock(dimension) ? Messages.locked(dimension) : Messages.alreadyLocked(dimension));
            }

            // /dimensions unlock <dimension>
            case "unlock" -> {
                Dimension dimension = dimensionArg(sender, args, "/dimensions unlock <overworld|nether|end>");
                if (dimension == null) return true;

                sender.sendMessage(dimensions.unlock(dimension) ? Messages.unlocked(dimension) : Messages.alreadyUnlocked(dimension));
            }

            // /dimensions bossbars <on|off>
            case "bossbars" -> {
                if (args.length < 2 || !(args[1].equalsIgnoreCase("on") || args[1].equalsIgnoreCase("off"))) {
                    sender.sendMessage(Messages.usage("/dimensions bossbars <on|off>"));
                    return true;
                }
                boolean enabled = args[1].equalsIgnoreCase("on");
                dimensions.setBossBars(enabled);
                sender.sendMessage(Messages.bossBarsToggled(enabled));
            }

            default -> sender.sendMessage(Messages.usage(Messages.USAGE_ADMIN));
        }
        return true;
    }

    private static Dimension dimensionArg(CommandSender sender, String[] args, String usage) {
        if (args.length < 2) {
            sender.sendMessage(Messages.usage(usage));
            return null;
        }
        Dimension dimension = Dimension.parse(args[1]);
        if (dimension == null) sender.sendMessage(Messages.unknownDimension(args[1]));
        return dimension;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission(Permissions.ADMIN)) return List.of();

        if (args.length == 1) return matching(SUBCOMMANDS, args[0]);

        if (args.length == 2) {
            return switch (args[0].toLowerCase(Locale.ROOT)) {
                case "lock", "unlock" -> matching(Arrays.stream(Dimension.values()).map(Dimension::id).toList(), args[1]);
                case "bossbars" -> matching(List.of("on", "off"), args[1]);
                default -> List.of();
            };
        }
        return List.of();
    }

    private static List<String> matching(List<String> options, String typed) {
        String lower = typed.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.startsWith(lower)).toList();
    }
}
