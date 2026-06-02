package com.librarymanager.view;

import com.librarymanager.pattern.observer.BorrowEvent;
import com.librarymanager.pattern.observer.LibraryObserver;
import com.librarymanager.service.DashboardService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class DashboardPanel extends JPanel implements LibraryObserver {

    private final DashboardService dashboardService;

    private final JLabel lblBooks    = makeStatLabel("0");
    private final JLabel lblMembers  = makeStatLabel("0");
    private final JLabel lblBorrows  = makeStatLabel("0");
    private final JLabel lblOverdue  = makeStatLabel("0");

    public DashboardPanel(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(30, 30, 30, 30));
        setBackground(new Color(245, 247, 250));

        add(buildTitle(), BorderLayout.NORTH);
        add(buildCards(), BorderLayout.CENTER);

        refresh();
    }

    private JLabel buildTitle() {
        JLabel title = new JLabel("Tableau de bord", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        title.setForeground(new Color(44, 62, 80));
        title.setBorder(new EmptyBorder(0, 0, 24, 0));
        return title;
    }

    private JPanel buildCards() {
        JPanel grid = new JPanel(new GridLayout(1, 4, 20, 0));
        grid.setOpaque(false);
        grid.add(buildCard("Livres au catalogue", lblBooks,   new Color(52, 152, 219)));
        grid.add(buildCard("Membres actifs",      lblMembers, new Color(46, 204, 113)));
        grid.add(buildCard("Emprunts en cours",   lblBorrows, new Color(230, 126, 34)));
        grid.add(buildCard("Retards",             lblOverdue, new Color(231, 76,  60)));
        return grid;
    }

    private JPanel buildCard(String title, JLabel valueLabel, Color color) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(color, 3, true),
                new EmptyBorder(20, 16, 20, 16)));

        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        titleLabel.setForeground(new Color(100, 100, 100));

        valueLabel.setForeground(color);
        valueLabel.setHorizontalAlignment(SwingConstants.CENTER);

        card.add(titleLabel,  BorderLayout.NORTH);
        card.add(valueLabel,  BorderLayout.CENTER);
        return card;
    }

    private static JLabel makeStatLabel(String text) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setFont(new Font("SansSerif", Font.BOLD, 42));
        return l;
    }

    public void refresh() {
        lblBooks.setText(String.valueOf(dashboardService.getTotalBooks()));
        lblMembers.setText(String.valueOf(dashboardService.getActiveMembers()));
        lblBorrows.setText(String.valueOf(dashboardService.getActiveBorrows()));
        lblOverdue.setText(String.valueOf(dashboardService.getOverdueBorrows()));
    }

    // ─── LibraryObserver ─────────────────────────────────────────────────────

    @Override
    public void onBorrowRegistered(BorrowEvent event) {
        SwingUtilities.invokeLater(this::refresh);
    }

    @Override
    public void onBookReturned(BorrowEvent event) {
        SwingUtilities.invokeLater(this::refresh);
    }

    @Override
    public void onCatalogUpdated() {
        SwingUtilities.invokeLater(this::refresh);
    }

    @Override
    public void onOverdueDetected(BorrowEvent event) {
        SwingUtilities.invokeLater(this::refresh);
    }
}
