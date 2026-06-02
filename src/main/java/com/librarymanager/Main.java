package com.librarymanager;

import com.librarymanager.dao.BookDao;
import com.librarymanager.dao.BorrowDao;
import com.librarymanager.dao.MemberDao;
import com.librarymanager.db.DatabaseConnection;
import com.librarymanager.db.DatabaseInitializer;
import com.librarymanager.db.DatabaseSeeder;
import com.librarymanager.pattern.observer.LibraryEventPublisher;
import com.librarymanager.service.*;
import com.librarymanager.thread.ThreadManager;
import com.librarymanager.view.MainFrame;
import com.librarymanager.view.*;

import javax.swing.*;
import java.io.File;

public class Main {

    public static void main(String[] args) {
        // ─── Base de données ─────────────────────────────────────────────────
        new File("resources").mkdirs();
        DatabaseConnection db = DatabaseConnection.getInstance();
        new DatabaseInitializer(db.getConnection()).initialize();

        // ─── DAOs ────────────────────────────────────────────────────────────
        BookDao   bookDao   = new BookDao(db);
        MemberDao memberDao = new MemberDao(db);
        BorrowDao borrowDao = new BorrowDao(db);

        // ─── Données de démonstration (si base vide) ─────────────────────────
        new DatabaseSeeder(db, bookDao, memberDao, borrowDao).seed();

        // ─── Observer bus ────────────────────────────────────────────────────
        LibraryEventPublisher publisher = new LibraryEventPublisher();

        // ─── Services ────────────────────────────────────────────────────────
        BookService     bookService     = new BookService(bookDao, publisher);
        MemberService   memberService   = new MemberService(memberDao, borrowDao);
        BorrowService   borrowService   = new BorrowService(borrowDao, bookDao, memberService, publisher);
        DashboardService dashboardService = new DashboardService(bookService, memberService, borrowService);

        // ─── Thread manager ──────────────────────────────────────────────────
        ThreadManager threadManager = new ThreadManager(borrowService, publisher);

        // ─── Interface Swing (EDT) ───────────────────────────────────────────
        SwingUtilities.invokeLater(() -> {
            // Panneaux créés ici pour les abonner au publisher
            com.librarymanager.view.DashboardPanel dashboardPanel =
                    new com.librarymanager.view.DashboardPanel(dashboardService);
            com.librarymanager.view.CatalogPanel catalogPanel =
                    new com.librarymanager.view.CatalogPanel(bookService);
            com.librarymanager.view.MemberPanel memberPanel =
                    new com.librarymanager.view.MemberPanel(memberService);
            com.librarymanager.view.BorrowPanel borrowPanel =
                    new com.librarymanager.view.BorrowPanel(borrowService, bookService, memberService, threadManager);
            com.librarymanager.view.OverduePanel overduePanel =
                    new com.librarymanager.view.OverduePanel(borrowService);

            // Abonnement Observer : les panneaux écoutent les événements métier
            publisher.subscribe(dashboardPanel);
            publisher.subscribe(catalogPanel);
            publisher.subscribe(borrowPanel);
            publisher.subscribe(overduePanel);

            // Fenêtre principale avec onglets
            MainFrame frame = new MainFrame(
                    bookService, memberService, borrowService, dashboardService, threadManager,
                    dashboardPanel, catalogPanel, memberPanel, borrowPanel, overduePanel);

            frame.setVisible(true);

            // Démarrage des threads de fond après l'affichage de la fenêtre
            threadManager.start();
        });
    }
}
