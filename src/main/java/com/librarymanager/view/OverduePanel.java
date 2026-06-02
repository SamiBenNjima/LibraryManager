package com.librarymanager.view;

import com.librarymanager.model.Borrow;
import com.librarymanager.pattern.observer.BorrowEvent;
import com.librarymanager.pattern.observer.LibraryObserver;
import com.librarymanager.service.BorrowService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.List;

public class OverduePanel extends JPanel implements LibraryObserver {

    private final BorrowService borrowService;

    private final String[] COLUMNS = {"ID", "Livre", "Adhérent", "Email", "Retour prévu", "Jours de retard", "Pénalité (€)"};
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final JLabel lblCount = new JLabel();

    public OverduePanel(BorrowService borrowService) {
        this.borrowService = borrowService;
        setLayout(new BorderLayout(0, 10));
        setBorder(new EmptyBorder(16, 16, 16, 16));

        add(buildHeader(),          BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        configureTable();
        refresh();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        lblCount.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblCount.setForeground(new Color(192, 57, 43));

        JButton btnRefresh = new JButton("Actualiser");
        btnRefresh.addActionListener(e -> refresh());

        header.add(lblCount,   BorderLayout.WEST);
        header.add(btnRefresh, BorderLayout.EAST);
        return header;
    }

    private void configureTable() {
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(50);
        table.setAutoCreateRowSorter(true);

        // Colonne "Jours de retard" en rouge
        table.getColumnModel().getColumn(5).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                setForeground(new Color(192, 57, 43));
                setFont(getFont().deriveFont(Font.BOLD));
                setHorizontalAlignment(SwingConstants.CENTER);
                return this;
            }
        });
    }

    public void refresh() {
        List<Borrow> overdue = borrowService.findOverdue();
        tableModel.setRowCount(0);
        for (Borrow b : overdue) {
            tableModel.addRow(new Object[]{
                b.getId(),
                b.getBook().getTitle(),
                b.getMember().getFullName(),
                b.getMember().getEmail(),
                b.getDueDate(),
                b.getDaysLate(),
                String.format("%.2f", b.getPenalty())
            });
        }
        String label = overdue.isEmpty()
                ? "Aucun retard en ce moment."
                : overdue.size() + " emprunt(s) en retard";
        lblCount.setText(label);
    }

    // ─── LibraryObserver ─────────────────────────────────────────────────────

    @Override public void onBorrowRegistered(BorrowEvent e) {}
    @Override public void onBookReturned(BorrowEvent e)     { SwingUtilities.invokeLater(this::refresh); }
    @Override public void onCatalogUpdated()                {}
    @Override public void onOverdueDetected(BorrowEvent e)  { SwingUtilities.invokeLater(this::refresh); }
}
