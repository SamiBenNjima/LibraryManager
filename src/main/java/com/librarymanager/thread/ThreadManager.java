package com.librarymanager.thread;

import com.librarymanager.model.Borrow;
import com.librarymanager.pattern.observer.LibraryEventPublisher;
import com.librarymanager.service.BorrowService;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * Gère le cycle de vie de tous les threads de fond de l'application.
 *
 * Pools :
 *   - scheduledPool (2 threads) : tâches planifiées récurrentes (scan retards, rappels)
 *   - notificationPool (4 threads)  : tâches one-shot (envoi notifications)
 */
public class ThreadManager {

    private static final Logger log = Logger.getLogger(ThreadManager.class.getName());

    /** Intervalle du scan des retards en heures (24h en production, 0 pour test immédiat). */
    private static final long OVERDUE_SCAN_INTERVAL_HOURS = 24;

    private final ScheduledExecutorService scheduledPool;
    private final ExecutorService notificationPool;

    private final BorrowService borrowService;
    private final LibraryEventPublisher publisher;

    public ThreadManager(BorrowService borrowService, LibraryEventPublisher publisher) {
        this.borrowService = borrowService;
        this.publisher = publisher;
        this.scheduledPool = Executors.newScheduledThreadPool(2,
                r -> {
                    Thread t = new Thread(r, "library-scheduler");
                    t.setDaemon(true); // ne bloque pas l'arrêt de la JVM
                    return t;
                });
        this.notificationPool = Executors.newFixedThreadPool(4,
                r -> {
                    Thread t = new Thread(r, "library-notifier");
                    t.setDaemon(true);
                    return t;
                });
    }

    /**
     * Démarre toutes les tâches planifiées.
     * À appeler une seule fois au lancement de l'application.
     */
    public void start() {
        startOverdueScanner();
        log.info("[ThreadManager] All background tasks started.");
    }

    /**
     * Planifie le scan des retards : première exécution immédiate,
     * puis toutes les 24h.
     */
    private void startOverdueScanner() {
        OverdueScannerTask scanTask = new OverdueScannerTask(borrowService, publisher);
        scheduledPool.scheduleAtFixedRate(
                scanTask,
                0,                            // délai initial : immédiat
                OVERDUE_SCAN_INTERVAL_HOURS,
                TimeUnit.HOURS
        );
        log.info("[ThreadManager] OverdueScanner scheduled every " + OVERDUE_SCAN_INTERVAL_HOURS + "h.");
    }

    /**
     * Soumet une notification one-shot (non bloquant pour l'EDT).
     */
    public void sendNotification(Borrow borrow, NotificationTask.NotificationType type) {
        notificationPool.submit(new NotificationTask(borrow, type));
    }

    /**
     * Arrêt propre : attend la fin des tâches en cours (max 5s) puis force l'arrêt.
     * À appeler dans le WindowListener de la MainFrame.
     */
    public void shutdown() {
        log.info("[ThreadManager] Shutting down thread pools...");
        scheduledPool.shutdown();
        notificationPool.shutdown();
        try {
            if (!scheduledPool.awaitTermination(5, TimeUnit.SECONDS)) scheduledPool.shutdownNow();
            if (!notificationPool.awaitTermination(5, TimeUnit.SECONDS)) notificationPool.shutdownNow();
        } catch (InterruptedException e) {
            scheduledPool.shutdownNow();
            notificationPool.shutdownNow();
            Thread.currentThread().interrupt();
        }
        log.info("[ThreadManager] All thread pools terminated.");
    }

    public boolean isRunning() {
        return !scheduledPool.isShutdown();
    }
}
