package com.librarymanager.pattern;

import com.librarymanager.pattern.strategy.FixedPenaltyStrategy;
import com.librarymanager.pattern.strategy.NoPenaltyStrategy;
import com.librarymanager.pattern.strategy.ProgressivePenaltyStrategy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PenaltyStrategy")
class PenaltyStrategyTest {

    // ─── FixedPenaltyStrategy ────────────────────────────────────────────────

    @Test
    @DisplayName("Fixed: 0 jours → 0 €")
    void fixed_zeroDays_returnsZero() {
        assertEquals(0.0, new FixedPenaltyStrategy().calculate(0));
    }

    @Test
    @DisplayName("Fixed: jours négatifs → 0 €")
    void fixed_negativeDays_returnsZero() {
        assertEquals(0.0, new FixedPenaltyStrategy().calculate(-5));
    }

    @Test
    @DisplayName("Fixed: 1 jour → 0.50 €")
    void fixed_oneDay_returnsHalfEuro() {
        assertEquals(0.50, new FixedPenaltyStrategy().calculate(1));
    }

    @Test
    @DisplayName("Fixed: 10 jours → 5.00 €")
    void fixed_tenDays_returnsFiveEuros() {
        assertEquals(5.00, new FixedPenaltyStrategy().calculate(10));
    }

    @Test
    @DisplayName("Fixed: taux personnalisé 1€/jour × 3 jours → 3 €")
    void fixed_customRate() {
        assertEquals(3.0, new FixedPenaltyStrategy(1.0).calculate(3));
    }

    // ─── ProgressivePenaltyStrategy ─────────────────────────────────────────

    @Test
    @DisplayName("Progressive: 7 jours → 7 × 0.50 = 3.50 €")
    void progressive_firstTier_sevenDays() {
        assertEquals(3.50, new ProgressivePenaltyStrategy().calculate(7));
    }

    @Test
    @DisplayName("Progressive: 14 jours → tier1 + tier2 = 3.50 + 5.25 = 8.75 €")
    void progressive_twoTiers_fourteenDays() {
        // tier1 : 7 × 0.50 = 3.50
        // tier2 : 7 × 0.75 = 5.25
        assertEquals(8.75, new ProgressivePenaltyStrategy().calculate(14));
    }

    @Test
    @DisplayName("Progressive: 21 jours → tier1 + tier2 + tier3 = 3.50 + 5.25 + 7.00 = 15.75 €")
    void progressive_threeTiers_twentyOneDays() {
        // tier3 : 7 × 1.00 = 7.00
        assertEquals(15.75, new ProgressivePenaltyStrategy().calculate(21));
    }

    @Test
    @DisplayName("Progressive: 0 jour → 0 €")
    void progressive_zeroDays_returnsZero() {
        assertEquals(0.0, new ProgressivePenaltyStrategy().calculate(0));
    }

    // ─── NoPenaltyStrategy ───────────────────────────────────────────────────

    @Test
    @DisplayName("No penalty: toujours 0 € peu importe les jours")
    void noPenalty_alwaysReturnsZero() {
        NoPenaltyStrategy strategy = new NoPenaltyStrategy();
        assertAll(
            () -> assertEquals(0.0, strategy.calculate(0)),
            () -> assertEquals(0.0, strategy.calculate(1)),
            () -> assertEquals(0.0, strategy.calculate(100))
        );
    }
}
