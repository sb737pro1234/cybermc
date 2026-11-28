package me.sbpro.cyberserverutils.commands.lag;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;

import me.sbpro.cyberserverutils.CyberServerUtils;
import me.sbpro.cyberserverutils.Messages;
import me.sbpro.cyberserverutils.clearing.EntityCounts;

/** /lag: TPS, MSPT, memory, then chunks/entities per world (hover a world for its top entity types). */
public final class LagCommand implements CommandExecutor {

    private final CyberServerUtils plugin;

    public LagCommand(CyberServerUtils plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        // /lag
        Runtime runtime = Runtime.getRuntime();
        long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024;
        long maxMb = runtime.maxMemory() / 1024 / 1024;

        sender.sendMessage(Messages.LAG_HEADER);
        sender.sendMessage(Messages.lagTps(Bukkit.getTPS()));
        sender.sendMessage(Messages.lagMspt(Bukkit.getAverageTickTime()));
        sender.sendMessage(Messages.lagMemory(usedMb, maxMb));

        int totalChunks = 0;
        int totalEntities = 0;
        for (World world : Bukkit.getWorlds()) {
            EntityCounts counts = new EntityCounts();
            for (Entity entity : world.getEntities()) {
                counts.add(entity.getType());
            }
            int chunks = world.getLoadedChunks().length;
            totalChunks += chunks;
            totalEntities += counts.total();
            sender.sendMessage(Messages.lagWorld(world.getName(), chunks, counts, world.getPlayerCount()));
        }
        sender.sendMessage(Messages.lagTotal(totalChunks, totalEntities));

        int remaining = plugin.clearManager().remaining();
        if (remaining >= 0) {
            sender.sendMessage(Messages.lagNextClear(remaining));
        }
        return true;
    }
}
