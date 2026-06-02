package com.librarymanager.thread;

import com.librarymanager.model.Borrow;
import com.librarymanager.pattern.observer.BorrowEvent;
import com.librarymanager.pattern.observer.LibraryEventPublisher;
import com.librarymanager.service.BorrowService;

import java.util.List;
import java.util.logging.Logger;

/**
 * Tâche planifiée : parcourt les emprunts actifs et publie un événement
 * OVERDUE_DETECTED pour chaque retard détecté.
 * Exécutée périodiquement par le ScheduledExecutorService (toutes les 24h).
 */
public class OverdueScannerTask implements Runnable {

    private static final Logger log = Logger.getLogger(OverdueScannerTask.class.getName());

    private final BorrowService borrowService;
    private final LibraryEventPublisher publisher;

    public OverdueScannerTask(BorrowService borrowService, LibraryEventPublisher publisher) {
        this.borrowService = borrowService;
        this.publisher = publisher;
    }

    @Override
    public void run() {
        log.info("[OverdueScanner] Scanning for overdue borrows...");
        try {
            List<Borrow> overdue = borrowService.findOverdue();

            for (Borrow borrow : overdue) {
                BorrowEvent event = new BorrowEvent(BorrowEvent.Type.OVERDUE_DETECTED, borrow);
                publisher.publishOverdueDetected(event);
                log.info("[OverdueScanner] Overdue: " + borrow.getBook().getTitle()
                        + " — " + borrow.getMember().getFullName()
                        + " (" + borrow.getDaysLate() + " days late)");
            }

            log.info("[OverdueScanner] Scan complete. Found " + overdue.size() + " overdue borrow(s).");
        } catch (Exception e) {
            // On attrape toutes les exceptions pour ne jamais tuer le thread planifié
            log.severe("[OverdueScanner] Error during scan: " + e.getMessage());
        }
    }
}
