package com.librarymanager.view.dialog;

import com.librarymanager.model.Member;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Dialog modal pour ajouter ou modifier un adhérent.
 */
public class MemberDialog extends JDialog {

    private final JTextField txtFirstName = new JTextField(20);
    private final JTextField txtLastName  = new JTextField(20);
    private final JTextField txtEmail     = new JTextField(20);

    private Member result;

    public MemberDialog(Frame parent, Member existing) {
        super(parent, existing == null ? "Inscrire un adhérent" : "Modifier l'adhérent", true);
        setLayout(new BorderLayout());

        if (existing != null) prefill(existing);

        add(buildForm(),           BorderLayout.CENTER);
        add(buildButtons(existing), BorderLayout.SOUTH);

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

        addRow(p, gbc, 0, "Prénom *", txtFirstName);
        addRow(p, gbc, 1, "Nom *",    txtLastName);
        addRow(p, gbc, 2, "Email *",  txtEmail);
        return p;
    }

    private void addRow(JPanel p, GridBagConstraints gbc, int row, String label, JComponent field) {
        gbc.gridx = 0; gbc.gridy = row; gbc.fill = GridBagConstraints.NONE;
        p.add(new JLabel(label), gbc);
        gbc.gridx = 1; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        p.add(field, gbc);
        gbc.weightx = 0;
    }

    private JPanel buildButtons(Member existing) {
        JButton btnOk     = new JButton(existing == null ? "Inscrire" : "Enregistrer");
        JButton btnCancel = new JButton("Annuler");

        btnOk.addActionListener(e -> {
            if (!validateForm()) return;
            result = toMember(existing);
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
        if (txtFirstName.getText().isBlank()) {
            warn("Le prénom est obligatoire.", txtFirstName); return false;
        }
        if (txtLastName.getText().isBlank()) {
            warn("Le nom est obligatoire.", txtLastName); return false;
        }
        if (txtEmail.getText().isBlank()) {
            warn("L'email est obligatoire.", txtEmail); return false;
        }
        return true;
    }

    private void warn(String msg, JComponent focus) {
        JOptionPane.showMessageDialog(this, msg, "Erreur", JOptionPane.WARNING_MESSAGE);
        focus.requestFocus();
    }

    private Member toMember(Member existing) {
        Member m = (existing != null) ? existing : new Member();
        m.setFirstName(txtFirstName.getText().trim());
        m.setLastName(txtLastName.getText().trim());
        m.setEmail(txtEmail.getText().trim());
        if (existing == null) {
            m.setStatus(com.librarymanager.model.MemberStatus.ACTIVE);
            m.setRegisteredAt(java.time.LocalDate.now());
        }
        return m;
    }

    private void prefill(Member m) {
        txtFirstName.setText(m.getFirstName());
        txtLastName.setText(m.getLastName());
        txtEmail.setText(m.getEmail() != null ? m.getEmail() : "");
    }

    public static Member show(Frame parent, Member existing) {
        MemberDialog dlg = new MemberDialog(parent, existing);
        dlg.setVisible(true);
        return dlg.result;
    }
}
