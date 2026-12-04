package me.sbpro.cyberstaff.staff;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * /staff (/mod, /moderate): one command for everything in CyberStaff.
 *
 *   /staff                -> the staff hub (StaffHub) for staff, the online staff list for everyone else
 *   /staff help           -> lists every /staff command
 *   /staff <sub> [args]   -> runs that command with the same permissions and tab completion, e.g.
 *                            /staff players Steve == /players Steve
 *   /staff online         -> online staff (the Cyber plugin's /onlinestaff)
 */
public final class StaffCommand implements CommandExecutor, TabCompleter {

    /** Cyber plugin's online staff list. */
    private static final String ONLINE_COMMAND = "onlinestaff";
    private static final String STAFF_PERMISSION = "cyber.staff";

    private static final List<StaffSubCommand> SUBCOMMANDS = List.of(
            sub("players", List.of("check", "view"), "players", "[player]", "SUS, reports, flags and punishments."),
            sub("inspect", List.of("lookup"), "inspect", "<player>", "Manage a player (or right-click them in staff mode)."),
            sub("mode", List.of("staffmode", "sm"), "staffmode", "", "Toggle staff mode."),
            sub("offend", List.of("punish"), "offend", "[player] [reason]", "Punish a player (menu if left out)."),
            sub("offence", List.of("offences"), "offence", "<new|list|change|remove|reset> ...", "Manage offences."),
            sub("sus", List.of(), "sus", "[add|remove] ...", "SUS reasons (/players)."),
            sub("reports", List.of(), "reports", "", "Reported players (/players)."),
            sub("flags", List.of("anticheat", "ac"), "flags", "[player]", "Anticheat flags."),
            sub("invsee", List.of("inventorysee", "inv"), "invsee", "<player>", "View a player's inventory."),
            sub("rollback", List.of("inventoryrollback", "ir", "rollbackinventory"), "inventoryrollback",
                    "[player]", "Restore inventories from backups."),
            sub("freeze", List.of(), "freeze", "<player|@a>", "Freeze or unfreeze a player."),
            sub("freezeall", List.of(), "freezeall", "", "Freeze or unfreeze everyone."),
            sub("vanish", List.of("v"), "vanish", "[player|list]", "Vanish menu."),
            sub("chat", List.of("staffchat", "sc"), "staffchat", "", "Toggle staff chat."),
            sub("clearchat", List.of(), "clearchat", "", "Clear the public chat."),
            sub("chatlock", List.of("lockchat"), "chatlock", "", "Lock or unlock the public chat."),
            sub("sign", List.of(), "sign", "", "Sign the item in your hand."),
            sub("guide", List.of("staffguide", "tutorial"), "staffguide", "", "Open the staff guide."),
            sub("reload", List.of(), "cyberstaff", List.of("reload"), "", "Reload CyberStaff's config.")
    );

    private final CyberStaff plugin;
    private final StaffHub hub;

    public StaffCommand(CyberStaff plugin) {
        this.plugin = plugin;
        this.hub = plugin.getStaffHub();
    }

    private static StaffSubCommand sub(String name, List<String> aliases, String command, String usage, String description) {
        return new StaffSubCommand(name, aliases, command, List.of(), usage, description);
    }

    private static StaffSubCommand sub(String name, List<String> aliases, String command, List<String> fixedArgs,
                                       String usage, String description) {
        return new StaffSubCommand(name, aliases, command, fixedArgs, usage, description);
    }

    // ================================================================
    //                             RUN
    // ================================================================

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        // /staff (or /staff menu / hub): the staff hub for staff, online staff for everyone else
        if (args.length == 0 || args[0].equalsIgnoreCase("menu") || args[0].equalsIgnoreCase("hub")) {
            if (sender instanceof org.bukkit.entity.Player player && sender.hasPermission(STAFF_PERMISSION)) {
                hub.open(player);
            } else if (sender.hasPermission(STAFF_PERMISSION)) {
                sendHelp(sender, label);
            } else {
                showOnlineStaff(sender);
            }
            return true;
        }

        String input = args[0];

        if (input.equalsIgnoreCase("online")) {
            showOnlineStaff(sender);
            return true;
        }

        if (input.equalsIgnoreCase("help") || input.equals("?")) {
            if (sender.hasPermission(STAFF_PERMISSION)) {
                sendHelp(sender, label);
            } else {
                sender.sendMessage(Messages.NO_PERMISSION);
            }
            return true;
        }

        StaffSubCommand sub = find(input);
        PluginCommand target = sub == null ? null : plugin.getCommand(sub.command());
        if (target == null) {
            sender.sendMessage(Messages.staffUnknownSubcommand(label));
            return true;
        }

        // execute() checks the command's own permission and sends its no-permission message.
        target.execute(sender, sub.command(), withFixedArgs(sub, Arrays.copyOfRange(args, 1, args.length)));
        return true;
    }

    private void showOnlineStaff(CommandSender sender) {
        if (Bukkit.getPluginCommand(ONLINE_COMMAND) == null) {
            sender.sendMessage(Messages.STAFF_ONLINE_UNAVAILABLE);
            return;
        }
        Bukkit.dispatchCommand(sender, ONLINE_COMMAND);
    }

    private void sendHelp(CommandSender sender, String label) {
        sender.sendMessage(Messages.staffHelpHeader(label));
        sender.sendMessage(Messages.staffHelpLine(label, "online", "", "Online staff."));
        for (StaffSubCommand sub : SUBCOMMANDS) {
            if (canUse(sender, sub)) {
                sender.sendMessage(Messages.staffHelpLine(label, sub.name(), sub.usage(), sub.description()));
            }
        }
    }

    // ================================================================
    //                          TAB COMPLETE
    // ================================================================

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {

        if (args.length == 0) {
            return List.of();
        }

        String input = args[0].toLowerCase(Locale.ROOT);

        // /staff <TAB>: only what the sender can use (aliases work but aren't listed)
        if (args.length == 1) {
            List<String> names = new ArrayList<>();
            if ("online".startsWith(input)) {
                names.add("online");
            }
            if (!sender.hasPermission(STAFF_PERMISSION)) {
                return names;
            }
            if ("menu".startsWith(input)) {
                names.add("menu");
            }
            for (StaffSubCommand sub : SUBCOMMANDS) {
                if (sub.name().startsWith(input) && canUse(sender, sub)) {
                    names.add(sub.name());
                }
            }
            return names;
        }

        // /staff <sub> ...<TAB>: the real command's own tab completion
        StaffSubCommand sub = find(input);
        PluginCommand target = sub == null ? null : plugin.getCommand(sub.command());
        if (target == null || !target.testPermissionSilent(sender)) {
            return List.of();
        }

        String[] rest = withFixedArgs(sub, Arrays.copyOfRange(args, 1, args.length));
        try {
            List<String> completions = target.tabComplete(sender, sub.command(), rest);
            return completions != null ? completions : List.of();
        } catch (RuntimeException exception) {
            return List.of();
        }
    }

    // ================================================================
    //                            HELPERS
    // ================================================================

    private static StaffSubCommand find(String input) {
        for (StaffSubCommand sub : SUBCOMMANDS) {
            if (sub.matches(input)) {
                return sub;
            }
        }
        return null;
    }

    private boolean canUse(CommandSender sender, StaffSubCommand sub) {
        PluginCommand target = plugin.getCommand(sub.command());
        return target != null && target.testPermissionSilent(sender);
    }

    private static String[] withFixedArgs(StaffSubCommand sub, String[] args) {
        if (sub.fixedArgs().isEmpty()) {
            return args;
        }
        List<String> all = new ArrayList<>(sub.fixedArgs());
        all.addAll(Arrays.asList(args));
        return all.toArray(String[]::new);
    }
}
