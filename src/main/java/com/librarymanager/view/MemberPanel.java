package com.librarymanager.view;

import com.librarymanager.model.Member;
import com.librarymanager.model.MemberStatus;
import com.librarymanager.service.MemberService;
import com.librarymanager.view.dialog.MemberDialog;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class MemberPanel extends JPanel {

    private final MemberService memberService;

    private final String[] COLUMNS = {"ID", "Prénom", "Nom", "Email", "Statut", "Inscrit le"};
    private final DefaultTableModel tableModel = new DefaultTableModel(COLUMNS, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable table = new JTable(tableModel);

    public MemberPanel(MemberService memberService) {
        this.memberService = memberService;
        setLayout(new BorderLayout(0, 10));
        setBorder(new EmptyBorder(16, 16, 16, 16));

        add(buildToolbar(),          BorderLayout.NORTH);
        add(new JScrollPane(table),  BorderLayout.CENTER);

        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setMaxWidth(50);
        table.getColumnModel().getColumn(4).setMaxWidth(90);
        table.setAutoCreateRowSorter(true);

        refresh();
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));

        JButton btnAdd      = new JButton("+ Inscrire");
        JButton btnEdit     = new JButton("Modifier");
        JButton btnSuspend  = new JButton("Suspendre");
        JButton btnActivate = new JButton("Réactiver");
        JButton btnHistory  = new JButton("Historique");

        btnAdd.addActionListener(e      -> addMember());
        btnEdit.addActionListener(e     -> editMember());
        btnSuspend.addActionListener(e  -> setStatus(MemberStatus.SUSPENDED));
        btnActivate.addActionListener(e -> setStatus(MemberStatus.ACTIVE));
        btnHistory.addActionListener(e  -> showHistory());

        bar.add(btnAdd);
        bar.add(btnEdit);
        bar.add(new JSeparator(SwingConstants.VERTICAL));
        bar.add(btnSuspend);
        bar.add(btnActivate);
        bar.add(new JSeparator(SwingConstants.VERTICAL));
        bar.add(btnHistory);
        return bar;
    }

    public void refresh() {
        tableModel.setRowCount(0);
        for (Member m : memberService.findAll()) {
            tableModel.addRow(new Object[]{
                m.getId(), m.getFirstName(), m.getLastName(),
                m.getEmail(), m.getStatus().name(),
                m.getRegisteredAt()
            });
        }
    }

    private void addMember() {
        Member m = MemberDialog.show(getParentFrame(), null);
        if (m != null) { memberService.register(m); refresh(); }
    }

    private void editMember() {
        Member selected = getSelectedMember();
        if (selected == null) return;
        Member updated = MemberDialog.show(getParentFrame(), selected);
        if (updated != null) { memberService.update(updated); refresh(); }
    }

    private void setStatus(MemberStatus status) {
        Member m = getSelectedMember();
        if (m == null) return;
        if (status == MemberStatus.SUSPENDED) memberService.suspend(m.getId());
        else memberService.activate(m.getId());
        refresh();
    }

    private void showHistory() {
        Member m = getSelectedMember();
        if (m == null) return;
        var history = memberService.getBorrowHistory(m.getId());
        if (history.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Aucun emprunt pour " + m.getFullName() + ".");
            return;
        }
        String[] cols = {"Livre", "Emprunté le", "Retour prévu", "Retourné le", "Pénalité"};
        DefaultTableModel model = new DefaultTableModel(cols, 0);
        history.forEach(b -> model.addRow(new Object[]{
            b.getBook().getTitle(), b.getBorrowDate(), b.getDueDate(),
            b.getReturnDate() != null ? b.getReturnDate() : "En cours",
            b.getPenalty() > 0 ? String.format("%.2f €", b.getPenalty()) : "-"
        }));
        JTable t = new JTable(model);
        t.setEnabled(false);
        JOptionPane.showMessageDialog(this, new JScrollPane(t),
                "Historique — " + m.getFullName(), JOptionPane.PLAIN_MESSAGE);
    }

    private Member getSelectedMember() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un adhérent.", "Attention", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        int id = (int) tableModel.getValueAt(table.convertRowIndexToModel(row), 0);
        return memberService.findById(id).orElse(null);
    }

    private Frame getParentFrame() {
        return (Frame) SwingUtilities.getWindowAncestor(this);
    }
}
