package me.sbpro.cybereconomyplus.withdraw;

import java.util.UUID;

public record MoneyNoteData(
        UUID noteId,
        double amount,
        UUID withdrawnByUuid,
        String withdrawnByName
) {
}
