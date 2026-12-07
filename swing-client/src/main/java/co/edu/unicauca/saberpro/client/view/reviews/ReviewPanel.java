package co.edu.unicauca.saberpro.client.view.reviews;

import co.edu.unicauca.saberpro.client.AppContext;
import co.edu.unicauca.saberpro.client.controller.ReviewController;
import co.edu.unicauca.saberpro.client.infra.Async;
import co.edu.unicauca.saberpro.client.model.Catalogs;
import co.edu.unicauca.saberpro.client.model.Dtos;
import co.edu.unicauca.saberpro.client.observer.Observer;
import co.edu.unicauca.saberpro.client.observer.Subject;
import co.edu.unicauca.saberpro.client.view.UiKit;
import co.edu.unicauca.saberpro.client.view.UiKit.ListTableModel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Map;

import static co.edu.unicauca.saberpro.client.view.UiKit.ListTableModel.col;

/**
 * Pestaña de revisión por pares. El administrador ve todas las rondas, asigna revisores y
 * decide las que quedan sin consenso; el revisor solo ve lo que tiene pendiente y lo evalúa.
 */
public class ReviewPanel extends JPanel implements Observer {

    private final AppContext ctx;
    private final boolean admin;
    private final ListTableModel<Dtos.ReviewSummary> model = new ListTableModel<>(
            col("Código", Dtos.ReviewSummary::questionCode),
            col("Título", Dtos.ReviewSummary::questionTitle),
            col("Tipo", Dtos.ReviewSummary::questionType),
            col("Ronda", Dtos.ReviewSummary::round),
            col("Estado", Dtos.ReviewSummary::statusName),
            col("Revisores", r -> r.reviewers() == null ? "" : String.join(", ", r.reviewers())),
            col("Pendientes", Dtos.ReviewSummary::pendingEvaluations),
            col("Creada", r -> UiKit.format(r.createdAt())));
    private final JTable table = new JTable(model);
    private final JComboBox<String> cbStatus = new JComboBox<>();
    private final JButton btnDetail = new JButton("Ver detalle");
    private final JButton btnAssign = new JButton("Asignar revisores");
    private final JButton btnDecide = new JButton("Decidir");
    private final JButton btnEvaluate = new JButton("Evaluar");

    public ReviewPanel(AppContext ctx) {
        super(new BorderLayout(6, 6));
        this.ctx = ctx;
        this.admin = ctx.session().hasRole("ADMINISTRADOR");
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton btnReload = new JButton("Actualizar");
        btnReload.addActionListener(e -> reload());
        if (admin) {
            cbStatus.addItem("");
            Catalogs.REVIEW_STATES.values().forEach(cbStatus::addItem);
            cbStatus.setSelectedItem(Catalogs.REVIEW_STATES.get("PENDIENTE_ASIGNACION"));
            cbStatus.addActionListener(e -> reload());
            top.add(new JLabel("Estado de la ronda:"));
            top.add(cbStatus);
        } else {
            top.add(new JLabel("Preguntas que tiene asignadas y aún no ha evaluado"));
        }
        top.add(btnReload);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) refreshButtons();
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) openDetail();
            }
        });

        btnDetail.addActionListener(e -> openDetail());
        btnAssign.addActionListener(e -> assign());
        btnDecide.addActionListener(e -> decide());
        btnEvaluate.addActionListener(e -> evaluate());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(btnDetail);
        if (admin) {
            actions.add(btnAssign);
            actions.add(btnDecide);
        } else {
            actions.add(btnEvaluate);
        }

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);

        ctx.reviews().addObserver(this);
        reload();
    }

    @Override
    public void update(Subject source, String event, Object data) {
        if (ReviewController.REVIEWS_CHANGED.equals(event)) {
            reload();
        }
    }

    private void reload() {
        String status = admin ? statusKey() : null;
        Async.run(() -> admin ? ctx.reviews().byStatus(status) : ctx.reviews().mine(),
                rows -> {
                    model.setRows(rows);
                    refreshButtons();
                },
                err -> UiKit.showError(this, err));
    }

    private String statusKey() {
        Object label = cbStatus.getSelectedItem();
        return Catalogs.REVIEW_STATES.entrySet().stream().filter(e -> e.getValue().equals(label))
                .map(Map.Entry::getKey).findFirst().orElse(null);
    }

    private Dtos.ReviewSummary selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.rowAt(table.convertRowIndexToModel(row));
    }

    private void refreshButtons() {
        Dtos.ReviewSummary s = selected();
        btnDetail.setEnabled(s != null);
        btnAssign.setEnabled(s != null && "PENDIENTE_ASIGNACION".equals(s.status()));
        btnDecide.setEnabled(s != null && "PENDIENTE_DECISION".equals(s.status()));
        btnEvaluate.setEnabled(s != null && "EN_CURSO".equals(s.status()));
    }

    private void openDetail() {
        Dtos.ReviewSummary s = selected();
        if (s == null) return;
        Async.run(() -> ctx.reviews().get(s.id()),
                d -> ReviewText.show(this, "Ronda " + d.summary().round() + " · " + d.summary().questionCode(),
                        ReviewText.detail(d)),
                err -> UiKit.showError(this, err));
    }

    private void assign() {
        Dtos.ReviewSummary s = selected();
        if (s == null) return;
        Async.run(() -> ctx.reviews().get(s.id()),
                d -> Async.run(() -> ctx.reviews().reviewers(),
                        users -> new AssignReviewersDialog(this, ctx, d, users).setVisible(true),
                        err -> UiKit.showError(this, err)),
                err -> UiKit.showError(this, err));
    }

    private void decide() {
        Dtos.ReviewSummary s = selected();
        if (s == null) return;
        Object[] options = {"Aprobar", "Rechazar", "Cancelar"};
        int choice = JOptionPane.showOptionDialog(this,
                "Los revisores no llegaron a un acuerdo sobre " + s.questionCode() + ".\n¿Qué decide?",
                "Decisión del administrador", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                options, options[2]);
        if (choice != 0 && choice != 1) return;
        boolean approve = choice == 0;
        String reason = JOptionPane.showInputDialog(this, approve
                ? "Comentario para el autor (opcional):" : "Motivo del rechazo (obligatorio):");
        if (reason == null) return;
        Async.run(() -> ctx.reviews().decide(s.id(), approve, reason),
                d -> UiKit.showInfo(this, s.questionCode() + ": " + d.summary().statusName()),
                err -> UiKit.showError(this, err));
    }

    private void evaluate() {
        Dtos.ReviewSummary s = selected();
        if (s == null) return;
        Async.run(() -> new Object[]{ctx.reviews().get(s.id()), ctx.reviews().form(s.id())},
                pair -> new EvaluationDialog(this, ctx, (Dtos.ReviewDetail) pair[0], (Dtos.EvaluationForm) pair[1])
                        .setVisible(true),
                err -> UiKit.showError(this, err));
    }

    /** Usado por el diálogo de asignación para no ofrecer al autor como revisor. */
    static List<Dtos.User> withoutAuthor(List<Dtos.User> users, Dtos.ReviewDetail d) {
        return users.stream().filter(u -> d.question() == null || !u.id().equals(d.question().authorId())).toList();
    }
}
