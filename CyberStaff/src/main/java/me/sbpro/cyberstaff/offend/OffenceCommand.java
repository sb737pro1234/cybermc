package me.sbpro.cyberstaff.offend;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * /offence <new|list|change|remove|reset> ...
 *
 * Offence history is shown in /players -> View Offences (replaces /offence check).
 */
public final class OffenceCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("new", "list", "change", "remove", "reset");

    private final CyberStaff plugin;

    public OffenceCommand(CyberStaff plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!sender.hasPermission("cyber.staff")) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(Messages.OFFENCE_USAGE);
            return true;
        }

        // Anything that changes offences needs staff mode (list doesn't).
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (!sub.equals("list") && SUBCOMMANDS.contains(sub)
                && !plugin.getStaffModeManager().require(sender)) {
            return true;
        }

        return switch (sub) {
            case "new" -> new OffenceNewCommand(plugin).execute(sender, args);
            case "list" -> new OffenceListCommand(plugin).execute(sender, args);
            case "change" -> new OffenceChangeCommand(plugin).execute(sender, args);
            case "remove" -> new OffenceRemoveCommand(plugin).execute(sender, args);
            case "reset" -> new OffenceResetCommand(plugin).execute(sender, args);
            default -> {
                sender.sendMessage(Messages.OFFENCE_USAGE);
                yield true;
            }
        };
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {

        if (!sender.hasPermission("cyber.staff") || args.length == 0) {
            return List.of();
        }

        if (args.length == 1) {
            String input = args[0].toLowerCase(Locale.ROOT);
            List<String> suggestions = new ArrayList<>();
            for (String sub : SUBCOMMANDS) {
                if (sub.startsWith(input)) {
                    suggestions.add(sub);
                }
            }
            return suggestions;
        }

        return switch (args[0].toLowerCase(Locale.ROOT)) {
            case "new" -> new OffenceNewCommand(plugin).tabComplete(sender, args);
            case "list" -> new OffenceListCommand(plugin).tabComplete(sender, args);
            case "change" -> new OffenceChangeCommand(plugin).tabComplete(sender, args);
            case "remove" -> new OffenceRemoveCommand(plugin).tabComplete(sender, args);
            case "reset" -> new OffenceResetCommand(plugin).tabComplete(sender, args);
            default -> List.of();
        };
    }
}
