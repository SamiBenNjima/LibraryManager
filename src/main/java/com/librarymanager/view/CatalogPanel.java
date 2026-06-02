package com.librarymanager.view;

import com.librarymanager.model.Book;
import com.librarymanager.pattern.observer.BorrowEvent;
import com.librarymanager.pattern.observer.LibraryObserver;
import com.librarymanager.service.BookService;
import com.librarymanager.view.dialog.BookDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class CatalogPanel extends JPanel implements LibraryObserver {

    private final BookService bookService;

    private final String[] COLUMNS = {"ID", "Titre", "Auteur", "ISBN", "Genre", "Total", "Disponibles"};
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(tableModel);
    private final JTextField txtSearch = new JTextField(20);

    public CatalogPanel(BookService bookService) {
        this.bookService = bookService;
        setLayout(new BorderLayout(0, 10));
        setBorder(new EmptyBorder(16, 16, 16, 16));

        add(buildToolbar(), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        configureTable();
        refresh();
    }

    private void configureTable() {
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(50);
        table.getColumnModel().getColumn(5).setMaxWidth(60);
        table.getColumnModel().getColumn(6).setMaxWidth(90);
        table.setAutoCreateRowSorter(true);
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new BorderLayout(10, 0));

        // Recherche
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        searchPanel.add(new JLabel("Rechercher :"));
        searchPanel.add(txtSearch);
        JButton btnSearch = new JButton("Chercher");
        JButton btnReset  = new JButton("Tous");
        btnSearch.addActionListener(e -> search());
        btnReset.addActionListener(e -> { txtSearch.setText(""); refresh(); });
        txtSearch.addActionListener(e -> search());
        searchPanel.add(btnSearch);
        searchPanel.add(btnReset);

        // Actions CRUD
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        JButton btnAdd    = new JButton("+ Ajouter");
        JButton btnEdit   = new JButton("Modifier");
        JButton btnDelete = new JButton("Supprimer");

        btnAdd.addActionListener(e -> addBook());
        btnEdit.addActionListener(e -> editBook());
        btnDelete.addActionListener(e -> deleteBook());

        actions.add(btnAdd);
        actions.add(btnEdit);
        actions.add(btnDelete);

        bar.add(searchPanel, BorderLayout.WEST);
        bar.add(actions,     BorderLayout.EAST);
        return bar;
    }

    private void search() {
        String q = txtSearch.getText().trim();
        populate(bookService.search(q));
    }

    public void refresh() {
        populate(bookService.findAll());
    }

    private void populate(List<Book> books) {
        tableModel.setRowCount(0);
        for (Book b : books) {
            tableModel.addRow(new Object[]{
                b.getId(), b.getTitle(), b.getAuthor(),
                b.getIsbn(), b.getGenre(),
                b.getTotalCopies(), b.getAvailableCopies()
            });
        }
    }

    private void addBook() {
        Book book = BookDialog.show(getParentFrame(), null);
        if (book != null) {
            bookService.addBook(book);
            refresh();
        }
    }

    private void editBook() {
        int row = table.getSelectedRow();
        if (row < 0) { warn("Sélectionnez un livre à modifier."); return; }
        int id = (int) tableModel.getValueAt(table.convertRowIndexToModel(row), 0);
        bookService.findById(id).ifPresent(existing -> {
            Book updated = BookDialog.show(getParentFrame(), existing);
            if (updated != null) {
                bookService.updateBook(updated);
                refresh();
            }
        });
    }

    private void deleteBook() {
        int row = table.getSelectedRow();
        if (row < 0) { warn("Sélectionnez un livre à supprimer."); return; }
        int id    = (int) tableModel.getValueAt(table.convertRowIndexToModel(row), 0);
        String title = (String) tableModel.getValueAt(table.convertRowIndexToModel(row), 1);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Supprimer \"" + title + "\" ?", "Confirmer", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            bookService.deleteBook(id);
            refresh();
        }
    }

    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Attention", JOptionPane.WARNING_MESSAGE);
    }

    private Frame getParentFrame() {
        return (Frame) SwingUtilities.getWindowAncestor(this);
    }

    // ─── LibraryObserver ─────────────────────────────────────────────────────

    @Override public void onBorrowRegistered(BorrowEvent e) { SwingUtilities.invokeLater(this::refresh); }
    @Override public void onBookReturned(BorrowEvent e)     { SwingUtilities.invokeLater(this::refresh); }
    @Override public void onCatalogUpdated()                { SwingUtilities.invokeLater(this::refresh); }
    @Override public void onOverdueDetected(BorrowEvent e)  {}
}
