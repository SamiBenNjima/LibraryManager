package com.librarymanager.pattern.strategy;

/**
 * Pénalité fixe : montant constant par jour de retard.
 * Ex. : 0.50 € / jour
 */
public class FixedPenaltyStrategy implements PenaltyStrategy {

    private final double ratePerDay;

    public FixedPenaltyStrategy() {
        this(0.50);
    }

    public FixedPenaltyStrategy(double ratePerDay) {
        this.ratePerDay = ratePerDay;
    }

    @Override
    public double calculate(long daysLate) {
        if (daysLate <= 0) return 0.0;
        return Math.round(daysLate * ratePerDay * 100.0) / 100.0;
    }

    public double getRatePerDay() { return ratePerDay; }
}
