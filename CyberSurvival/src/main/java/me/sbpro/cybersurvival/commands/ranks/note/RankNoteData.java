package me.sbpro.cybersurvival.commands.ranks.note;

import java.util.UUID;

/** What a Rank Note item carries in its persistent data. */
public record RankNoteData(UUID noteId, String rankId) {
}
