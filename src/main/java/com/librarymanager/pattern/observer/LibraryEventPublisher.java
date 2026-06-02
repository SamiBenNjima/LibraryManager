package com.librarymanager.pattern.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Gestionnaire centralisé des observers.
 * CopyOnWriteArrayList garantit la sécurité en environnement multi-thread
 * (ajout/suppression d'observers pendant une notification).
 */
public class LibraryEventPublisher {

    private final List<LibraryObserver> observers = new CopyOnWriteArrayList<>();

    public void subscribe(LibraryObserver observer) {
        observers.add(observer);
    }

    public void unsubscribe(LibraryObserver observer) {
        observers.remove(observer);
    }

    public void publishBorrowRegistered(BorrowEvent event) {
        for (LibraryObserver o : observers) o.onBorrowRegistered(event);
    }

    public void publishBookReturned(BorrowEvent event) {
        for (LibraryObserver o : observers) o.onBookReturned(event);
    }

    public void publishCatalogUpdated() {
        for (LibraryObserver o : observers) o.onCatalogUpdated();
    }

    public void publishOverdueDetected(BorrowEvent event) {
        for (LibraryObserver o : observers) o.onOverdueDetected(event);
    }

    public int getObserverCount() {
        return observers.size();
    }
}
