package me.sbpro.cyberstaff.punishment;

import me.sbpro.cyberstaff.Messages;

public record Punishment(PunishmentType type, String duration) {

    /** "60 Days Ban", "Permanent Ban", "Warning" - same wording staff and players see. */
    public String display() {
        return Messages.punishmentText(type, duration);
    }
}
