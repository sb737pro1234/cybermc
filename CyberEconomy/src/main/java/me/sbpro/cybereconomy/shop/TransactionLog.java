package me.sbpro.cybereconomy.shop;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

/** Writes shop transactions to transactions.log (off the main thread) and/or the console. */
final class TransactionLog {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final JavaPlugin plugin;
    private final File file;
    private final boolean toFile;
    private final boolean toConsole;

    TransactionLog(JavaPlugin plugin, boolean toFile, boolean toConsole) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "transactions.log");
        this.toFile = toFile;
        this.toConsole = toConsole;
    }

    /** "SBPro bought 16x Diamond for $1,600 with the buy screen." */
    void log(String line) {
        if (toConsole) plugin.getLogger().info(line);
        if (!toFile) return;

        String entry = "[" + LocalDateTime.now().format(TIME) + "] " + line + System.lineSeparator();
        if (!plugin.isEnabled()) {
            write(entry);
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> write(entry));
    }

    private synchronized void write(String entry) {
        try (BufferedWriter writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            writer.write(entry);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not write to transactions.log: " + exception.getMessage());
        }
    }
}
