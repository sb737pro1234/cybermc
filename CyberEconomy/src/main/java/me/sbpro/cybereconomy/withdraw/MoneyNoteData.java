package me.sbpro.cybereconomy.withdraw;

import java.util.UUID;

/** A money note's data. withdrawnBy is null for notes made with /banknote give. */
public record MoneyNoteData(
        UUID noteId,
        double amount,
        UUID withdrawnByUuid,
        String withdrawnByName
) {
}
