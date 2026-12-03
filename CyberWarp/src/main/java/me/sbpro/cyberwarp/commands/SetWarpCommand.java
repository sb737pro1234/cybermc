package me.sbpro.cyberwarp.commands;

import me.sbpro.cyberwarp.Messages;
import me.sbpro.cyberwarp.warp.WarpHelper;
import net.kyori.adventure.text.Component;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** /setspawn, /setwarzone, /setcrates: saves the sender's location as one warp. */
public final class SetWarpCommand implements CommandExecutor {

    private final WarpHelper warpHelper;
    private final String warpName;
    private final Component setMessage;

    public SetWarpCommand(WarpHelper warpHelper, String warpName, Component setMessage) {
        this.warpHelper = warpHelper;
        this.warpName = warpName;
        this.setMessage = setMessage;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }
        warpHelper.setWarp(warpName, player.getLocation());
        player.sendMessage(setMessage);
        return true;
    }
}
