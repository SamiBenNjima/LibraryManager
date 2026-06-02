package com.librarymanager.thread;

import com.librarymanager.model.Borrow;

import java.util.logging.Logger;

/**
 * Tâche one-shot : simule l'envoi d'une notification (email / SMS)
 * à un adhérent lors d'un emprunt ou d'un retard.
 * Soumise à l'ExecutorService pour ne pas bloquer l'EDT Swing.
 */
public class NotificationTask implements Runnable {

    public enum NotificationType {
        BORROW_CONFIRMATION,
        RETURN_REMINDER,
        OVERDUE_ALERT
    }

    private static final Logger log = Logger.getLogger(NotificationTask.class.getName());

    private final Borrow borrow;
    private final NotificationType type;

    public NotificationTask(Borrow borrow, NotificationType type) {
        this.borrow = borrow;
        this.type = type;
    }

    @Override
    public void run() {
        String recipient = borrow.getMember().getEmail();
        String message = buildMessage();
        // Simulation : en production, remplacer par un vrai client SMTP
        log.info(String.format("[Notification] [%s] To: %s | %s", type, recipient, message));
    }

    private String buildMessage() {
        return switch (type) {
            case BORROW_CONFIRMATION -> String.format(
                    "Emprunt confirmé : \"%s\" — retour attendu le %s.",
                    borrow.getBook().getTitle(), borrow.getDueDate());

            case RETURN_REMINDER -> String.format(
                    "Rappel : \"%s\" doit être retourné avant le %s.",
                    borrow.getBook().getTitle(), borrow.getDueDate());

            case OVERDUE_ALERT -> String.format(
                    "Retard de %d jour(s) pour \"%s\". Pénalité en cours.",
                    borrow.getDaysLate(), borrow.getBook().getTitle());
        };
    }
}
