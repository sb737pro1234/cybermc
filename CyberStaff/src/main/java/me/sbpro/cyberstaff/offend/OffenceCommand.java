package me.sbpro.cyberstaff.offend;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.sus.SusCommand;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class OffenceCommand
        implements CommandExecutor, TabCompleter {

    private final CyberStaff plugin;
    private final SusCommand susCommand;

    public OffenceCommand(CyberStaff plugin) {
        this.plugin = plugin;
        this.susCommand = new SusCommand(plugin);
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {

        /*
         * SUS has separate permissions, so handle it
         * before checking cyber.staff.
         */
        if (args.length > 0
                && args[0].equalsIgnoreCase("sus")) {

            return susCommand.executeFromOffence(
                    sender,
                    args
            );
        }

        /*
         * All normal offence commands require
         * cyber.staff.
         */
        if (!sender.hasPermission("cyber.staff")) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage(Messages.OFFENCE_USAGE);
            return true;
        }

        // Anything that changes offences needs staff mode (check/list don't).
        String sub = args[0].toLowerCase(Locale.ROOT);
        if ((sub.equals("new") || sub.equals("change") || sub.equals("remove") || sub.equals("reset"))
                && !plugin.getStaffModeManager().require(sender)) {
            return true;
        }

        return switch (
                args[0].toLowerCase(Locale.ROOT)
                ) {

            case "new" ->
                    new OffenceNewCommand(plugin)
                            .execute(sender, args);

            case "check" ->
                    new OffenceCheckCommand(plugin)
                            .execute(sender, args);

            case "list" ->
                    new OffenceListCommand(plugin)
                            .execute(sender, args);

            case "change" ->
                    new OffenceChangeCommand(plugin)
                            .execute(sender, args);

            case "remove" ->
                    new OffenceRemoveCommand(plugin)
                            .execute(sender, args);

            case "reset" ->
                    new OffenceResetCommand(plugin)
                            .execute(sender, args);

            default -> {
                sender.sendMessage(Messages.OFFENCE_USAGE);
                yield true;
            }
        };
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {

        /*
         * ============================================================
         *                    /offence sus ...
         * ============================================================
         */

        if (args.length > 0
                && args[0].equalsIgnoreCase("sus")) {

            return susCommand.tabCompleteFromOffence(
                    sender,
                    args
            );
        }

        /*
         * ============================================================
         *                  /offence <TAB>
         * ============================================================
         */

        if (args.length == 1) {

            String input =
                    args[0].toLowerCase(Locale.ROOT);

            List<String> suggestions =
                    new ArrayList<>();

            /*
             * Normal offence commands.
             */
            if (sender.hasPermission("cyber.staff")) {

                addIfMatches(
                        suggestions,
                        "new",
                        input
                );

                addIfMatches(
                        suggestions,
                        "check",
                        input
                );

                addIfMatches(
                        suggestions,
                        "list",
                        input
                );

                addIfMatches(
                        suggestions,
                        "change",
                        input
                );

                addIfMatches(
                        suggestions,
                        "remove",
                        input
                );

                addIfMatches(
                        suggestions,
                        "reset",
                        input
                );
            }

            /*
             * SUS has its own permissions.
             *
             * This allows:
             * /offence s<TAB>
             *
             * even when the player doesn't have
             * cyber.staff.
             */
            if (hasSusPermission(sender)) {

                addIfMatches(
                        suggestions,
                        "sus",
                        input
                );
            }

            return suggestions;
        }

        /*
         * ============================================================
         *                NORMAL SUBCOMMAND COMPLETION
         * ============================================================
         */

        if (!sender.hasPermission("cyber.staff")) {
            return List.of();
        }

        String subCommand =
                args[0].toLowerCase(Locale.ROOT);

        return switch (subCommand) {

            case "new" ->
                    new OffenceNewCommand(plugin)
                            .tabComplete(sender, args);

            case "check" ->
                    new OffenceCheckCommand(plugin)
                            .tabComplete(sender, args);

            case "list" ->
                    new OffenceListCommand(plugin)
                            .tabComplete(sender, args);

            case "change" ->
                    new OffenceChangeCommand(plugin)
                            .tabComplete(sender, args);

            case "remove" ->
                    new OffenceRemoveCommand(plugin)
                            .tabComplete(sender, args);

            case "reset" ->
                    new OffenceResetCommand(plugin)
                            .tabComplete(sender, args);

            default ->
                    List.of();
        };
    }

    /**
     * Adds a suggestion when the user's current input
     * starts with the supplied command.
     */
    private void addIfMatches(
            List<String> suggestions,
            String value,
            String input
    ) {

        if (value.startsWith(input)) {
            suggestions.add(value);
        }
    }

    /**
     * Checks whether the sender has any SUS permission.
     *
     * This is deliberately separate from cyber.staff.
     */
    private boolean hasSusPermission(
            CommandSender sender
    ) {

        return sender.hasPermission(
                "cyber.staff.sus"
        )
                || sender.hasPermission(
                "cyber.staff.sus.add"
        )
                || sender.hasPermission(
                "cyber.staff.sus.remove"
        );
    }
}