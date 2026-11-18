package me.sbpro.cyberhub.commands.survival;

import me.sbpro.cyberhub.CyberHub;
import me.sbpro.cyberhub.Messages;
import me.sbpro.cyberhub.items.selector.ServerConnector;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SurvivalCommand implements CommandExecutor {

    /** Name of the survival server in velocity.toml. */
    private static final String SURVIVAL_SERVER = "survival";

    private final CyberHub plugin;

    public SurvivalCommand(CyberHub plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        // /survival
        player.sendMessage(Messages.SENDING_TO_SURVIVAL);
        ServerConnector.connect(plugin, player, SURVIVAL_SERVER);

        return true;
    }
}
