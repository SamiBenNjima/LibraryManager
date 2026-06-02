package com.librarymanager.view;

import com.librarymanager.service.*;
import com.librarymanager.thread.ThreadManager;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MainFrame extends JFrame {

    public MainFrame(BookService bookService,
                     MemberService memberService,
                     BorrowService borrowService,
                     DashboardService dashboardService,
                     ThreadManager threadManager,
                     DashboardPanel dashboardPanel,
                     CatalogPanel   catalogPanel,
                     MemberPanel    memberPanel,
                     BorrowPanel    borrowPanel,
                     OverduePanel   overduePanel) {

        setTitle("LibraryManager");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        setPreferredSize(new Dimension(1100, 700));

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                threadManager.shutdown();
                dispose();
                System.exit(0);
            }
        });

        // ─── Onglets ─────────────────────────────────────────────────────────
        JTabbedPane tabs = new JTabbedPane(JTabbedPane.TOP);
        tabs.addTab("Tableau de bord", dashboardPanel);
        tabs.addTab("Catalogue",       catalogPanel);
        tabs.addTab("Adhérents",       memberPanel);
        tabs.addTab("Emprunts",        borrowPanel);
        tabs.addTab("Retards",         overduePanel);

        // Rafraîchir le panneau actif à chaque changement d'onglet
        tabs.addChangeListener(e -> {
            Component selected = tabs.getSelectedComponent();
            if      (selected instanceof DashboardPanel p) p.refresh();
            else if (selected instanceof CatalogPanel p)   p.refresh();
            else if (selected instanceof MemberPanel p)    p.refresh();
            else if (selected instanceof BorrowPanel p)    p.refresh();
            else if (selected instanceof OverduePanel p)   p.refresh();
        });

        setContentPane(tabs);
        pack();
        setLocationRelativeTo(null);
    }
}
