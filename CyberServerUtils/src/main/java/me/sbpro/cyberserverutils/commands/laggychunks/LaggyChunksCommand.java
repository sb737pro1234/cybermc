package me.sbpro.cyberserverutils.commands.laggychunks;

import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;

/** Opens a menu of the laggiest chunks inside any online player's view distance, across every world. */
public final class LaggyChunksCommand implements CommandExecutor, TabCompleter {

    private final CyberServerUtils plugin;

    public LaggyChunksCommand(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player player)) {
            sender.sendMessage(Messages.PLAYER_ONLY);
            return true;
        }

        if (!plugin.chunkFinderEnabled()) {
            player.sendMessage(Messages.CHUNKS_DISABLED);
            return true;
        }

        if (args.length > 0) {
            player.sendMessage(Messages.usageLaggyChunks(label));
            return true;
        }

        // /laggychunks
        int threshold = Math.max(1, plugin.getConfig().getInt("chunk-finder.entity-threshold", 50));
        List<ChunkResult> results = ChunkResult.scan(threshold);
        if (results.isEmpty()) {
            player.sendMessage(Messages.noLaggyChunks(threshold));
            return true;
        }
        player.openInventory(new LaggyChunksMenuHolder(results, threshold, 0).getInventory());
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] args) {
        return List.of();
    }
}
