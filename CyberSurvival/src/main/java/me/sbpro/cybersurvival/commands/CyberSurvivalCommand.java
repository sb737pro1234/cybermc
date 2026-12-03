package me.sbpro.cybersurvival.commands;

import me.sbpro.cybersurvival.CyberSurvival;
import me.sbpro.cybersurvival.Messages;
import me.sbpro.cybersurvival.world.GameRuleManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.List;

public class CyberSurvivalCommand implements CommandExecutor, TabCompleter {

    private final CyberSurvival plugin;

    public CyberSurvivalCommand(CyberSurvival plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!sender.hasPermission("cyber.admin")) {
            sender.sendMessage(Messages.NO_PERMISSION);
            return true;
        }

        // /cybersurvival reload
        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();

            GameRuleManager gameRules = plugin.getGameRuleManager();
            gameRules.load();
            int worlds = gameRules.applyAll();

            if (plugin.getTabManager() != null) {
                plugin.getTabManager().reload();
            }

            sender.sendMessage(Messages.CONFIG_RELOADED);
            sender.sendMessage(gameRules.isEnabled()
                    ? Messages.gameRulesApplied(worlds)
                    : Messages.GAMERULES_DISABLED);

            for (String invalid : gameRules.getInvalidEntries()) {
                sender.sendMessage(Messages.invalidGameRule(invalid));
            }
            return true;
        }

        sender.sendMessage(Messages.usageCyberSurvival(label));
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
