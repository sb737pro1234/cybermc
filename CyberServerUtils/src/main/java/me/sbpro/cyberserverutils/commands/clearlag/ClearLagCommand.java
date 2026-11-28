package me.sbpro.cyberserverutils.commands.clearlag;

import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;
import me.sbpro.cyberserverutils.clearing.ClearManager;
import me.sbpro.cyberserverutils.clearing.EntityCounts;

public final class ClearLagCommand implements CommandExecutor, TabCompleter {

    private static final String ADMIN_PERMISSION = "cyber.clearlag.admin";

    private final CyberServerUtils plugin;

    public ClearLagCommand(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        ClearManager clearManager = plugin.clearManager();
        boolean admin = sender.hasPermission(ADMIN_PERMISSION);

        // /clearlag
        if (args.length == 0) {
            int remaining = clearManager.remaining();
            if (remaining < 0) {
                sender.sendMessage(Messages.CLEAR_DISABLED);
            } else if (remaining == 0 && clearManager.gateBlocking()) {
                sender.sendMessage(Messages.CLEAR_WAITING);
            } else {
                sender.sendMessage(Messages.nextClear(remaining));
            }
            return true;
        }

        if (args.length != 1 || !(args[0].equalsIgnoreCase("now") || args[0].equalsIgnoreCase("status"))) {
            sender.sendMessage(Messages.usageClearLag(label, admin));
            return true;
        }

        if (!admin) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        if (!clearManager.running()) {
            sender.sendMessage(Messages.CLEAR_DISABLED);
            return true;
        }

        // /clearlag now
        if (args[0].equalsIgnoreCase("now")) {
            long start = System.currentTimeMillis();
            EntityCounts cleared = clearManager.clear();
            sender.sendMessage(Messages.clearedManually(cleared.total(), System.currentTimeMillis() - start));
            if (cleared.total() > 0) {
                sender.sendMessage(Messages.breakdown(cleared));
            }
            clearManager.broadcastComplete(cleared.total());
            return true;
        }

        // /clearlag status
        sender.sendMessage(Messages.STATUS_HEADER);
        sender.sendMessage(Messages.statusNext(clearManager.remaining(),
                clearManager.remaining() == 0 && clearManager.gateBlocking()));
        sender.sendMessage(Messages.statusInterval(clearManager.activeInterval(), clearManager.settings(), clearManager.sampledMetric()));
        sender.sendMessage(Messages.statusGate(clearManager.settings(), clearManager.currentMspt(),
                clearManager.sustainedSeconds(), clearManager.gateBlocking()));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && sender.hasPermission(ADMIN_PERMISSION)) {
            String input = args[0].toLowerCase();
            return List.of("now", "status").stream().filter(option -> option.startsWith(input)).toList();
        }
        return List.of();
    }
}
