package me.sbpro.cybersurvival.commands.hub;

import me.sbpro.cybersurvival.CyberSurvival;
import me.sbpro.cybersurvival.Messages;
import me.sbpro.cybersurvival.util.ServerConnector;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class HubCommand implements CommandExecutor {

    /** Name of the hub server in velocity.toml. */
    private static final String HUB_SERVER = "hub";

    private final CyberSurvival plugin;

    public HubCommand(CyberSurvival plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        // /hub
        player.sendMessage(Messages.SENDING_TO_HUB);
        ServerConnector.connect(plugin, player, HUB_SERVER);

        return true;
    }
}
