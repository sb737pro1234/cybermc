package me.sbpro.cyberchat.tags.note;

import java.util.UUID;

/** What a Tag Note item carries in its persistent data. */
public record TagNoteData(UUID noteId, String tagId) {
}
