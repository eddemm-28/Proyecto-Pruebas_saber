package co.edu.unicauca.saberpro.client.view.reviews;

import co.edu.unicauca.saberpro.client.AppContext;
import co.edu.unicauca.saberpro.client.infra.Async;
import co.edu.unicauca.saberpro.client.model.Dtos;
import co.edu.unicauca.saberpro.client.view.UiKit;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.List;

/** El administrador escoge entre 2 y 3 revisores; el autor de la pregunta no aparece en la lista. */
class AssignReviewersDialog extends JDialog {

    AssignReviewersDialog(Component parent, AppContext ctx, Dtos.ReviewDetail d, List<Dtos.User> users) {
        super(SwingUtilities.getWindowAncestor(parent), "Asignar revisores · " + d.summary().questionCode(),
                ModalityType.APPLICATION_MODAL);

        DefaultListModel<Dtos.User> listModel = new DefaultListModel<>();
        ReviewPanel.withoutAuthor(users, d).forEach(listModel::addElement);
        JList<Dtos.User> list = new JList<>(listModel);
        list.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        list.setCellRenderer((l, u, i, sel, focus) -> {
            JLabel lbl = new JLabel(u.fullName() + "  (" + u.login() + ")");
            lbl.setOpaque(true);
            lbl.setBorder(BorderFactory.createEmptyBorder(3, 6, 3, 6));
            lbl.setBackground(sel ? l.getSelectionBackground() : l.getBackground());
            lbl.setForeground(sel ? l.getSelectionForeground() : l.getForeground());
            return lbl;
        });

        JButton ok = new JButton("Asignar");
        JButton cancel = new JButton("Cancelar");
        cancel.addActionListener(e -> dispose());
        ok.addActionListener(e -> {
            List<Dtos.ReviewerRef> chosen = list.getSelectedValuesList().stream()
                    .map(u -> new Dtos.ReviewerRef(u.id(), u.login())).toList();
            ok.setEnabled(false);
            Async.run(() -> ctx.reviews().assign(d.summary().id(), chosen),
                    r -> {
                        UiKit.showInfo(this, "Ronda en curso con " + chosen.size() + " revisores.");
                        dispose();
                    },
                    err -> {
                        ok.setEnabled(true);
                        UiKit.showError(this, err);
                    });
        });

        JPanel content = new JPanel(new BorderLayout(6, 6));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(new JLabel("<html>Seleccione entre 2 y 3 revisores (Ctrl + clic).<br>"
                + "El autor <b>" + ReviewText.esc(d.question() == null ? "" : d.question().authorLogin())
                + "</b> no puede revisar su propia pregunta.</html>"), BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(list);
        sp.setPreferredSize(new Dimension(380, 240));
        content.add(sp, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(ok);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        pack();
        setLocationRelativeTo(parent);
    }
}
