package com.librarymanager.pattern.strategy;

public interface PenaltyStrategy {
    /**
     * @param daysLate nombre de jours de retard (> 0)
     * @return montant de la pénalité en euros
     */
    double calculate(long daysLate);
}
