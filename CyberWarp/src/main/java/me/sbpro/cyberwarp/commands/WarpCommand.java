package me.sbpro.cyberwarp.commands;

import me.sbpro.cyberwarp.Messages;
import me.sbpro.cyberwarp.warp.WarpHelper;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/** /spawn, /warzone, /crates: starts the countdown teleport to one warp. */
public final class WarpCommand implements CommandExecutor {

    private final WarpHelper warpHelper;
    private final String warpName;

    public WarpCommand(WarpHelper warpHelper, String warpName) {
        this.warpHelper = warpHelper;
        this.warpName = warpName;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }
        warpHelper.teleport(player, warpName);
        return true;
    }
}
