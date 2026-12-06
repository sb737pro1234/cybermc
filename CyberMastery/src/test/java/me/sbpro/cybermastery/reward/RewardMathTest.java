package me.sbpro.cybermastery.reward;

import me.sbpro.cybermastery.bonus.SellBonus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RewardMathTest {

    @Test
    void coinsPerLevel() {
        assertEquals(1, CoinRewards.coinsFor(1));
        assertEquals(3, CoinRewards.coinsFor(5));
        assertEquals(10, CoinRewards.coinsFor(10));
        assertEquals(3, CoinRewards.coinsFor(45));
    }

    @Test
    void coinsForAWholeType() {
        // 36 normal + 5 fifths (5,15,25,35,45) x 3 + 4 tenths x 10
        assertEquals(91, CoinRewards.coinsBetween(0, 45));
        assertEquals(0, CoinRewards.coinsBetween(12, 12));
        assertEquals(1 + 1 + 1 + 1 + 3, CoinRewards.coinsBetween(0, 5));
    }

    @Test
    void milestones() {
        assertEquals(0, SellBonus.milestones(0, 585));
        assertEquals(0, SellBonus.milestones(58, 585));
        assertEquals(1, SellBonus.milestones(59, 585));
        assertEquals(9, SellBonus.milestones(584, 585));
        assertEquals(10, SellBonus.milestones(585, 585));
    }

    @Test
    void multiplierText() {
        assertEquals("1x", SellBonus.multiplier(0));
        assertEquals("1.075x", SellBonus.multiplier(7.5));
        assertEquals("1.75x", SellBonus.multiplier(75));
    }
}
