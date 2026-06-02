package com.librarymanager.view.dialog;

import com.librarymanager.model.Book;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Dialog modal pour ajouter ou modifier un livre.
 * Retourne null si l'utilisateur annule.
 */
public class BookDialog extends JDialog {

    private final JTextField txtTitle   = new JTextField(20);
    private final JTextField txtAuthor  = new JTextField(20);
    private final JTextField txtIsbn    = new JTextField(20);
    private final JTextField txtGenre   = new JTextField(20);
    private final JSpinner   spnCopies  = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));

    private Book result;

    public BookDialog(Frame parent, Book existing) {
        super(parent, existing == null ? "Ajouter un livre" : "Modifier le livre", true);
        setLayout(new BorderLayout());

        if (existing != null) prefill(existing);

        JPanel form = buildForm();
        JPanel buttons = buildButtons(existing);

        add(form,    BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        pack();
        setLocationRelativeTo(parent);
        setResizable(false);
    }

    private JPanel buildForm() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(new EmptyBorder(16, 20, 8, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;

        addRow(p, gbc, 0, "Titre *",     txtTitle);
        addRow(p, gbc, 1, "Auteur *",    txtAuthor);
        addRow(p, gbc, 2, "ISBN",        txtIsbn);
        addRow(p, gbc, 3, "Genre",       txtGenre);
        addRow(p, gbc, 4, "Exemplaires", spnCopies);
        return p;
    }

    private void addRow(JPanel p, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0; gbc.gridy = row; gbc.fill = GridBagConstraints.NONE;
        p.add(new JLabel(label), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        p.add(field, gbc);
        gbc.weightx = 0;
    }

    private JPanel buildButtons(Book existing) {
        JButton btnOk     = new JButton(existing == null ? "Ajouter" : "Enregistrer");
        JButton btnCancel = new JButton("Annuler");

        btnOk.addActionListener(e -> {
            if (!validateForm()) return;
            result = toBook(existing);
            dispose();
        });
        btnCancel.addActionListener(e -> dispose());

        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        p.setBorder(new EmptyBorder(0, 8, 8, 8));
        p.add(btnCancel);
        p.add(btnOk);
        return p;
    }

    private boolean validateForm() {
        if (txtTitle.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "Le titre est obligatoire.", "Erreur", JOptionPane.WARNING_MESSAGE);
            txtTitle.requestFocus();
            return false;
        }
        if (txtAuthor.getText().isBlank()) {
            JOptionPane.showMessageDialog(this, "L'auteur est obligatoire.", "Erreur", JOptionPane.WARNING_MESSAGE);
            txtAuthor.requestFocus();
            return false;
        }
        return true;
    }

    private Book toBook(Book existing) {
        Book b = (existing != null) ? existing : new Book();
        b.setTitle(txtTitle.getText().trim());
        b.setAuthor(txtAuthor.getText().trim());
        b.setIsbn(txtIsbn.getText().trim());
        b.setGenre(txtGenre.getText().trim());
        int copies = (Integer) spnCopies.getValue();
        b.setTotalCopies(copies);
        if (existing == null) b.setAvailableCopies(copies);
        return b;
    }

    private void prefill(Book b) {
        txtTitle.setText(b.getTitle());
        txtAuthor.setText(b.getAuthor());
        txtIsbn.setText(b.getIsbn() != null ? b.getIsbn() : "");
        txtGenre.setText(b.getGenre() != null ? b.getGenre() : "");
        spnCopies.setValue(b.getTotalCopies());
    }

    /** Affiche le dialog et retourne le livre saisi, ou null si annulé. */
    public static Book show(Frame parent, Book existing) {
        BookDialog dlg = new BookDialog(parent, existing);
        dlg.setVisible(true);
        return dlg.result;
    }
}
