package com.librarymanager.pattern.strategy;

/**
 * Stratégie d'exonération : aucune pénalité.
 * Utilisable pour certains profils (ex. : personnel de la bibliothèque).
 */
public class NoPenaltyStrategy implements PenaltyStrategy {

    @Override
    public double calculate(long daysLate) {
        return 0.0;
    }
}
