package com.librarymanager.pattern.strategy;

/**
 * Pénalité progressive : le tarif augmente par paliers.
 *   Jours  1–7  : baseRate / jour
 *   Jours  8–14 : baseRate * 1.5 / jour
 *   Jours 15+   : baseRate * 2   / jour
 */
public class ProgressivePenaltyStrategy implements PenaltyStrategy {

    private final double baseRate;

    public ProgressivePenaltyStrategy() {
        this(0.50);
    }

    public ProgressivePenaltyStrategy(double baseRate) {
        this.baseRate = baseRate;
    }

    @Override
    public double calculate(long daysLate) {
        if (daysLate <= 0) return 0.0;

        double total = 0.0;

        long tier1 = Math.min(daysLate, 7);
        total += tier1 * baseRate;

        if (daysLate > 7) {
            long tier2 = Math.min(daysLate - 7, 7);
            total += tier2 * baseRate * 1.5;
        }

        if (daysLate > 14) {
            long tier3 = daysLate - 14;
            total += tier3 * baseRate * 2.0;
        }

        return Math.round(total * 100.0) / 100.0;
    }

    public double getBaseRate() { return baseRate; }
}
