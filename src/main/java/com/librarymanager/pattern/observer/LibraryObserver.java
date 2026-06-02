package com.librarymanager.pattern.observer;

public interface LibraryObserver {
    void onBorrowRegistered(BorrowEvent event);
    void onBookReturned(BorrowEvent event);
    void onCatalogUpdated();
    void onOverdueDetected(BorrowEvent event);
}
