package me.sbpro.cyberserverutils.commands.serverutils;

import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;

public final class ServerUtilsCommand implements CommandExecutor, TabCompleter {

    private final CyberServerUtils plugin;

    public ServerUtilsCommand(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!sender.hasPermission("cyber.admin")) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        // /serverutils reload
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reload();
            sender.sendMessage(Messages.CONFIG_RELOADED);
            return true;
        }

        sender.sendMessage(Messages.usageServerUtils(label));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 1 && sender.hasPermission("cyber.admin") && "reload".startsWith(args[0].toLowerCase())) {
            return List.of("reload");
        }
        return List.of();
    }
}
