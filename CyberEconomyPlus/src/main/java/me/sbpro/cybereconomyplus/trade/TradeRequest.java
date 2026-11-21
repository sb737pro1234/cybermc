package me.sbpro.cybereconomyplus.trade;

import java.util.UUID;

/** A pending /trade request from sender to receiver, sent at {@code time} (millis). */
public record TradeRequest(UUID sender, UUID receiver, long time) {

    public boolean involves(UUID player) {
        return sender.equals(player) || receiver.equals(player);
    }
}
