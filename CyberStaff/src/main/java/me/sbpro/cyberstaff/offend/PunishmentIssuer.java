package me.sbpro.cyberstaff.offend;

import me.sbpro.cyberstaff.CyberStaff;
import me.sbpro.cyberstaff.Messages;
import me.sbpro.cyberstaff.punishment.OffenceRecord;
import me.sbpro.cyberstaff.punishment.Punishment;
import me.sbpro.cyberstaff.punishment.PunishmentType;
import me.sbpro.cyberstaff.reason.PunishmentReason;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

/** Issues a punishment and tells everyone involved. Shared by /offend and the /offend menu. */
public final class PunishmentIssuer {

    private PunishmentIssuer() {
    }

    public static void issue(CyberStaff plugin, CommandSender sender, UUID targetUuid, String targetName,
                             PunishmentReason reason) {

        UUID staffUuid = sender instanceof Player player ? player.getUniqueId() : new UUID(0L, 0L);
        String staffName = sender instanceof Player ? sender.getName() : "Console";

        plugin.getPunishmentManager()
                .issue(targetUuid, targetName, reason, staffUuid, staffName)
                .whenComplete((result, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {

                    if (throwable != null) {
                        plugin.getLogger().severe("Database error while issuing punishment to "
                                + targetName + ": " + throwable.getMessage());
                        sender.sendMessage(Messages.DATABASE_ERROR);
                        return;
                    }

                    if (!result.success()) {
                        sender.sendMessage(Messages.INVALID_PUNISHMENT);
                        plugin.getLogger().severe("Could not punish " + targetName + ": " + result.error());
                        return;
                    }

                    OffenceRecord record = result.record();

                    // Apply the punishment immediately if the target is online.
                    if (record.punishmentType() != PunishmentType.WARNING) {
                        Player onlineTarget = Bukkit.getPlayer(record.playerUuid());
                        if (onlineTarget != null && onlineTarget.isOnline()) {
                            onlineTarget.kick(record.punishmentType() == PunishmentType.BAN
                                    ? Messages.banScreen(record)
                                    : Messages.muteScreen(record));
                        }
                    }

                    for (Component message : Messages.punishmentIssued(
                            record.playerName(),
                            record.reasonName(),
                            plugin.getPunishmentConfig().getTier(record.tier()).orElseThrow(),
                            record.offenceNumber(),
                            new Punishment(record.punishmentType(), record.duration()))) {
                        sender.sendMessage(message);
                    }

                    plugin.getLogger().info(sender.getName()
                            + " punished " + record.playerName()
                            + " | Reason: " + record.reasonName()
                            + " | Tier: " + record.tier()
                            + " | Offence: " + record.offenceNumber()
                            + " | Punishment: " + record.duration() + " " + record.punishmentType());
                }));
    }
}
