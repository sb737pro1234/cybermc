package me.sbpro.cyberchat.chatcolor;

import me.sbpro.cyberchat.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class ChatColorCommand implements CommandExecutor {

    private final ChatColorManager manager;

    public ChatColorCommand(
            ChatColorManager manager
    ) {
        this.manager = manager;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {

        if (!(sender instanceof Player player)) {

            sender.sendMessage(Messages.PLAYER_ONLY);

            return true;
        }

        if (!player.hasPermission(
                "cyber.chatcolor.command"
        )) {

            player.sendMessage(Messages.NO_PERMISSION);

            return true;
        }

        // /chatcolor <#hex>
        if (args.length >= 1) {

            ChatColorMenu.applyCustom(
                    player,
                    manager,
                    args[0]
            );

            return true;
        }

        // /chatcolor (CyberSurvival's /settings marks the player first, so the menu gets a Back button)
        Plugin survival = player.getServer().getPluginManager().getPlugin("CyberSurvival");
        boolean fromSettings = survival != null && player.hasMetadata(ChatColorMenu.FROM_SETTINGS_METADATA);
        if (fromSettings) {
            player.removeMetadata(ChatColorMenu.FROM_SETTINGS_METADATA, survival);
        }
        ChatColorMenu.setFromSettings(player, fromSettings);

        ChatColorMenu.open(
                player,
                manager
        );

        return true;
    }
}