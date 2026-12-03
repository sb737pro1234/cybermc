package me.sbpro.cyberstaff.rollback.menu;

import java.util.UUID;

/**
 * Whose backups are being looked at.
 *
 * @param back where Back/Esc in their backup types dialog goes (the rollback player list or the
 *             /players dialog), or null to just close it
 */
public record RollbackTarget(UUID uuid, String name, Runnable back) {
}
