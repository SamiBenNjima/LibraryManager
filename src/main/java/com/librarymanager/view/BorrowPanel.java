package com.librarymanager.view;

import com.librarymanager.exception.MemberSuspendedException;
import com.librarymanager.exception.NoAvailableCopyException;
import com.librarymanager.model.Book;
import com.librarymanager.model.Borrow;
import com.librarymanager.model.Member;
import com.librarymanager.pattern.observer.BorrowEvent;
import com.librarymanager.pattern.observer.LibraryObserver;
import com.librarymanager.service.BookService;
import com.librarymanager.service.BorrowService;
import com.librarymanager.service.MemberService;
import com.librarymanager.thread.NotificationTask;
import com.librarymanager.thread.ThreadManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class BorrowPanel extends JPanel implements LibraryObserver {

    private final BorrowService borrowService;
    private final BookService bookService;
    private final MemberService memberService;
    private final ThreadManager threadManager;

    private final String[] COLUMNS = {"ID", "Livre", "Adhérent", "Emprunté le", "Retour prévu", "Statut"};
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(tableModel);

    public BorrowPanel(BorrowService borrowService, BookService bookService,
                       MemberService memberService, ThreadManager threadManager) {
        this.borrowService = borrowService;
        this.bookService = bookService;
        this.memberService = memberService;
        this.threadManager = threadManager;

        setLayout(new BorderLayout(0, 10));
        setBorder(new EmptyBorder(16, 16, 16, 16));

        add(buildToolbar(),         BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(50);
        table.setAutoCreateRowSorter(true);

        refresh();
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));

        JButton btnBorrow = new JButton("+ Nouvel emprunt");
        JButton btnReturn = new JButton("Valider retour");
        JButton btnAll    = new JButton("Tous");
        JButton btnActive = new JButton("En cours");

        btnBorrow.addActionListener(e -> newBorrow());
        btnReturn.addActionListener(e -> returnBorrow());
        btnAll.addActionListener(e    -> populate(borrowService.findAll()));
        btnActive.addActionListener(e -> populate(borrowService.findActive()));

        bar.add(btnBorrow);
        bar.add(btnReturn);
        bar.add(new JSeparator(SwingConstants.VERTICAL));
        bar.add(btnAll);
        bar.add(btnActive);
        return bar;
    }

    public void refresh() {
        populate(borrowService.findActive());
    }

    private void populate(List<Borrow> borrows) {
        tableModel.setRowCount(0);
        for (Borrow b : borrows) {
            String status = b.isReturned() ? "Retourné"
                    : b.isOverdue() ? "EN RETARD"
                    : "En cours";
            tableModel.addRow(new Object[]{
                b.getId(), b.getBook().getTitle(), b.getMember().getFullName(),
                b.getBorrowDate(), b.getDueDate(), status
            });
        }
    }

    private void newBorrow() {
        List<Book> books = bookService.findAll().stream()
                .filter(Book::isAvailable).toList();
        List<Member> members = memberService.findAll().stream()
                .filter(Member::isActive).toList();

        if (books.isEmpty())   { warn("Aucun livre disponible."); return; }
        if (members.isEmpty()) { warn("Aucun membre actif."); return; }

        Book selectedBook = (Book) JOptionPane.showInputDialog(
                this, "Choisir un livre :", "Nouvel emprunt",
                JOptionPane.PLAIN_MESSAGE, null, books.toArray(), books.get(0));
        if (selectedBook == null) return;

        Member selectedMember = (Member) JOptionPane.showInputDialog(
                this, "Choisir un adhérent :", "Nouvel emprunt",
                JOptionPane.PLAIN_MESSAGE, null, members.toArray(), members.get(0));
        if (selectedMember == null) return;

        try {
            boolean ok = borrowService.borrowBook(selectedBook.getId(), selectedMember.getId());
            if (!ok) {
                warn("Le système est momentanément occupé. Réessayez.");
            }
        } catch (NoAvailableCopyException ex) {
            warn("Aucun exemplaire disponible pour ce livre.");
        } catch (MemberSuspendedException ex) {
            warn("Cet adhérent est suspendu et ne peut pas emprunter.");
        }
    }

    private void returnBorrow() {
        int row = table.getSelectedRow();
        if (row < 0) { warn("Sélectionnez un emprunt à retourner."); return; }

        int borrowId = (int) tableModel.getValueAt(table.convertRowIndexToModel(row), 0);
        String status = (String) tableModel.getValueAt(table.convertRowIndexToModel(row), 5);

        if ("Retourné".equals(status)) { warn("Ce livre a déjà été retourné."); return; }

        try {
            borrowService.returnBook(borrowId);
            refresh();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Attention", JOptionPane.WARNING_MESSAGE);
    }

    // ─── LibraryObserver ─────────────────────────────────────────────────────

    @Override public void onBorrowRegistered(BorrowEvent e) {
        SwingUtilities.invokeLater(this::refresh);
        threadManager.sendNotification(e.getBorrow(), NotificationTask.NotificationType.BORROW_CONFIRMATION);
    }

    @Override public void onBookReturned(BorrowEvent e) {
        SwingUtilities.invokeLater(this::refresh);
    }

    @Override public void onCatalogUpdated()               { SwingUtilities.invokeLater(this::refresh); }
    @Override public void onOverdueDetected(BorrowEvent e) { SwingUtilities.invokeLater(this::refresh); }
}
