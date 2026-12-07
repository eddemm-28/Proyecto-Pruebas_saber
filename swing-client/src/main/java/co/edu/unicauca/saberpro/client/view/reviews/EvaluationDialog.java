package co.edu.unicauca.saberpro.client.view.reviews;

import co.edu.unicauca.saberpro.client.AppContext;
import co.edu.unicauca.saberpro.client.infra.Async;
import co.edu.unicauca.saberpro.client.model.Catalogs;
import co.edu.unicauca.saberpro.client.model.Dtos;
import co.edu.unicauca.saberpro.client.view.UiKit;
import co.edu.unicauca.saberpro.client.view.UiKit.ListTableModel;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static co.edu.unicauca.saberpro.client.view.UiKit.ListTableModel.col;

/**
 * Formulario de evaluación de un revisor. Los criterios llegan del servidor (cada tipo de
 * pregunta tiene su propio formulario), así que aquí solo se pintan.
 */
class EvaluationDialog extends JDialog {

    private final Map<String, JSpinner> scores = new LinkedHashMap<>();
    private final List<Dtos.ReviewObservation> observations = new ArrayList<>();
    private final ListTableModel<Dtos.ReviewObservation> obsModel = new ListTableModel<>(
            col("Campo", o -> Catalogs.label(Catalogs.OBSERVATION_FIELDS, o.field())),
            col("Gravedad", o -> Catalogs.label(Catalogs.SEVERITIES, o.severity())),
            col("Observación", Dtos.ReviewObservation::text));

    EvaluationDialog(Component parent, AppContext ctx, Dtos.ReviewDetail d, Dtos.EvaluationForm form) {
        super(SwingUtilities.getWindowAncestor(parent), "Evaluar " + d.summary().questionCode(),
                ModalityType.APPLICATION_MODAL);

        // izquierda: la pregunta tal como la envió el autor
        StringBuilder html = new StringBuilder("<html><body style='font-family:sans-serif;padding:6px'>");
        ReviewText.question(html, d.question());
        JScrollPane questionPane = ReviewText.pane(html.append("</body></html>").toString(), new Dimension(420, 520));

        // derecha: criterios, veredicto y observaciones
        JPanel criteria = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 4);
        c.anchor = GridBagConstraints.WEST;
        int row = 0;
        for (Dtos.Criterion cr : form.criteria()) {
            c.gridy = row++;
            c.gridx = 0;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            JLabel lbl = new JLabel("<html>" + ReviewText.esc(cr.description())
                    + (cr.critical() ? " <b style='color:#C62828'>*</b>" : "") + "</html>");
            criteria.add(lbl, c);
            c.gridx = 1;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            JSpinner sp = new JSpinner(new SpinnerNumberModel(form.maxScore(), form.minScore(), form.maxScore(), 1));
            scores.put(cr.code(), sp);
            criteria.add(sp, c);
        }
        JPanel criteriaBox = new JPanel(new BorderLayout());
        criteriaBox.setBorder(BorderFactory.createTitledBorder(form.name() + " (escala " + form.minScore() + " a "
                + form.maxScore() + ")"));
        criteriaBox.add(criteria, BorderLayout.CENTER);
        criteriaBox.add(new JLabel("<html><span style='color:#C62828'>*</span> criterio crítico: "
                + form.criticalFailScore() + " o menos rechaza la pregunta</html>"), BorderLayout.SOUTH);

        JRadioButton approve = new JRadioButton("Aprueba", true);
        JRadioButton reject = new JRadioButton("Rechaza");
        ButtonGroup verdict = new ButtonGroup();
        verdict.add(approve);
        verdict.add(reject);
        JPanel verdictBox = new JPanel(new FlowLayout(FlowLayout.LEFT));
        verdictBox.setBorder(BorderFactory.createTitledBorder("Veredicto"));
        verdictBox.add(approve);
        verdictBox.add(reject);

        JComboBox<String> cbField = new JComboBox<>(Catalogs.OBSERVATION_FIELDS.values().toArray(String[]::new));
        JComboBox<String> cbSeverity = new JComboBox<>(Catalogs.SEVERITIES.values().toArray(String[]::new));
        JTextField txtObs = new JTextField(18);
        JButton btnAdd = new JButton("Agregar");
        JButton btnRemove = new JButton("Quitar");
        JTable obsTable = new JTable(obsModel);
        btnAdd.addActionListener(e -> {
            if (txtObs.getText().isBlank()) return;
            observations.add(new Dtos.ReviewObservation(keyOf(Catalogs.OBSERVATION_FIELDS, cbField),
                    keyOf(Catalogs.SEVERITIES, cbSeverity), txtObs.getText().trim()));
            obsModel.setRows(observations);
            txtObs.setText("");
        });
        btnRemove.addActionListener(e -> {
            int r = obsTable.getSelectedRow();
            if (r >= 0) {
                observations.remove(r);
                obsModel.setRows(observations);
            }
        });
        JPanel obsInput = new JPanel(new FlowLayout(FlowLayout.LEFT));
        obsInput.add(cbField);
        obsInput.add(cbSeverity);
        obsInput.add(txtObs);
        obsInput.add(btnAdd);
        obsInput.add(btnRemove);
        JPanel obsBox = new JPanel(new BorderLayout());
        obsBox.setBorder(BorderFactory.createTitledBorder("Observaciones para el autor"));
        obsBox.add(obsInput, BorderLayout.NORTH);
        JScrollPane obsScroll = new JScrollPane(obsTable);
        obsScroll.setPreferredSize(new Dimension(460, 120));
        obsBox.add(obsScroll, BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout(4, 4));
        right.add(new JScrollPane(criteriaBox), BorderLayout.NORTH);
        JPanel middle = new JPanel(new BorderLayout(4, 4));
        middle.add(verdictBox, BorderLayout.NORTH);
        middle.add(obsBox, BorderLayout.CENTER);
        right.add(middle, BorderLayout.CENTER);

        JButton send = new JButton("Enviar evaluación");
        JButton cancel = new JButton("Cancelar");
        cancel.addActionListener(e -> dispose());
        send.addActionListener(e -> {
            if (reject.isSelected() && observations.isEmpty()) {
                UiKit.showInfo(this, "Si rechaza, deje al menos una observación para que el autor sepa qué corregir.");
                return;
            }
            int ok = JOptionPane.showConfirmDialog(this, "Una vez enviada la evaluación no se puede cambiar. ¿Enviar?",
                    "Confirmar", JOptionPane.YES_NO_OPTION);
            if (ok != JOptionPane.YES_OPTION) return;
            Map<String, Integer> values = new LinkedHashMap<>();
            scores.forEach((code, sp) -> values.put(code, (Integer) sp.getValue()));
            Dtos.EvaluationRequest req = new Dtos.EvaluationRequest(values, approve.isSelected() ? "APRUEBA" : "RECHAZA",
                    List.copyOf(observations));
            send.setEnabled(false);
            Async.run(() -> ctx.reviews().evaluate(d.summary().id(), req),
                    r -> {
                        UiKit.showInfo(this, "Evaluación registrada. Estado de la ronda: " + r.summary().statusName());
                        dispose();
                    },
                    err -> {
                        send.setEnabled(true);
                        UiKit.showError(this, err);
                    });
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(send);
        right.add(buttons, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, questionPane, right);
        split.setResizeWeight(0.45);
        split.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        setContentPane(split);
        pack();
        setLocationRelativeTo(parent);
    }

    private static String keyOf(Map<String, String> catalog, JComboBox<String> cb) {
        Object label = cb.getSelectedItem();
        return catalog.entrySet().stream().filter(e -> e.getValue().equals(label)).map(Map.Entry::getKey)
                .findFirst().orElse(null);
    }
}
