package me.sbpro.cybereconomy.withdraw;

import java.util.UUID;

public record MoneyNoteData(
        UUID noteId,
        double amount,
        UUID withdrawnByUuid,
        String withdrawnByName
) {
}
