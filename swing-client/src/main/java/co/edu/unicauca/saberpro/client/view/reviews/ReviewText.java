package co.edu.unicauca.saberpro.client.view.reviews;

import co.edu.unicauca.saberpro.client.model.Catalogs;
import co.edu.unicauca.saberpro.client.model.Dtos;
import co.edu.unicauca.saberpro.client.view.UiKit;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;
import java.util.Map;

/** Arma el HTML de una ronda (pregunta, evaluaciones y decisión) para mostrarlo en un JEditorPane. */
final class ReviewText {

    private ReviewText() {
    }

    static void show(Component parent, String title, String html) {
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(parent), title, JDialog.ModalityType.MODELESS);
        d.setContentPane(pane(html, new Dimension(760, 560)));
        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
    }

    static JScrollPane pane(String html, Dimension size) {
        JEditorPane p = new JEditorPane("text/html", html);
        p.setEditable(false);
        p.setCaretPosition(0);
        JScrollPane sp = new JScrollPane(p);
        sp.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        sp.setPreferredSize(size);
        return sp;
    }

    static String detail(Dtos.ReviewDetail d) {
        StringBuilder sb = open();
        Dtos.ReviewSummary s = d.summary();
        sb.append("<p>Ronda ").append(s.round()).append(" · <b>").append(esc(s.statusName())).append("</b>");
        if (s.assignedBy() != null) sb.append(" · asignada por ").append(esc(s.assignedBy()));
        sb.append("</p>");
        question(sb, d.question());
        evaluations(sb, d.evaluations());
        decision(sb, d.decision());
        return sb.append("</body></html>").toString();
    }

    static String history(List<Dtos.RoundHistory> rounds) {
        StringBuilder sb = open();
        if (rounds.isEmpty()) {
            sb.append("<p>Esta pregunta todavía no ha pasado por revisión.</p>");
        }
        for (Dtos.RoundHistory r : rounds) {
            sb.append("<h3>Ronda ").append(r.round()).append(" · ").append(esc(r.statusName())).append("</h3>");
            sb.append("<p style='color:#666'>Creada ").append(UiKit.format(r.createdAt()));
            if (r.decidedAt() != null) sb.append(" · cerrada ").append(UiKit.format(r.decidedAt()));
            sb.append("</p>");
            evaluations(sb, r.evaluations());
            decision(sb, r.decision());
            sb.append("<hr>");
        }
        return sb.append("</body></html>").toString();
    }

    static void question(StringBuilder sb, Dtos.ReviewQuestion q) {
        if (q == null) return;
        sb.append("<h2>").append(esc(q.code())).append(" · ").append(esc(q.title())).append("</h2>");
        sb.append("<p>").append(esc(Catalogs.label(Catalogs.TYPES, q.type()))).append(" · ")
                .append(esc(q.competence())).append(" › ").append(esc(q.topic())).append(" › ")
                .append(esc(q.subtopic())).append(" · Dificultad: ")
                .append(esc(Catalogs.label(Catalogs.DIFFICULTIES, q.difficulty()))).append("</p>");
        sb.append("<p><b>Contexto</b><br>").append(esc(q.context())).append("</p>");
        sb.append("<p><b>").append(esc(q.statement())).append("</b></p><ol type='A'>");
        if (q.options() != null) {
            for (Dtos.Option o : q.options()) {
                boolean ok = o.label().equals(q.correctOption());
                sb.append("<li>").append(ok ? "<b style='color:#2E7D32'>" : "").append(esc(o.text()))
                        .append(ok ? " (correcta)</b>" : "").append("</li>");
            }
        }
        sb.append("</ol><p><b>Justificación</b><br>").append(esc(q.justification())).append("</p>");
    }

    private static void evaluations(StringBuilder sb, List<Dtos.ReviewEvaluation> evaluations) {
        if (evaluations == null || evaluations.isEmpty()) {
            sb.append("<p><i>Sin evaluaciones visibles todavía.</i></p>");
            return;
        }
        for (Dtos.ReviewEvaluation e : evaluations) {
            boolean approves = "APRUEBA".equals(e.verdict());
            sb.append("<p><b>").append(esc(e.reviewer())).append("</b>: <span style='color:")
                    .append(approves ? "#2E7D32" : "#C62828").append("'>")
                    .append(approves ? "aprueba" : "rechaza").append("</span> · promedio ")
                    .append(String.format("%.2f", e.average())).append("<br>");
            if (e.scores() != null) {
                for (Map.Entry<String, Integer> sc : e.scores().entrySet()) {
                    sb.append(esc(sc.getKey())).append(": ").append(sc.getValue()).append(" &nbsp; ");
                }
            }
            sb.append("</p>");
            if (e.observations() != null && !e.observations().isEmpty()) {
                sb.append("<ul>");
                for (Dtos.ReviewObservation o : e.observations()) {
                    sb.append("<li>[").append(esc(Catalogs.label(Catalogs.SEVERITIES, o.severity()))).append("] ")
                            .append(esc(Catalogs.label(Catalogs.OBSERVATION_FIELDS, o.field()))).append(": ")
                            .append(esc(o.text())).append("</li>");
                }
                sb.append("</ul>");
            }
        }
    }

    private static void decision(StringBuilder sb, Dtos.ReviewDecision dec) {
        if (dec == null) return;
        sb.append("<p style='background:#F2F2F2;padding:4px'><b>Decisión: ").append(esc(dec.outcome())).append("</b>");
        if (dec.rule() != null) sb.append(" (").append(esc(Catalogs.label(Catalogs.DECISION_RULES, dec.rule()))).append(")");
        if (dec.averageScore() != null) sb.append(" · promedio ").append(String.format("%.2f", dec.averageScore()));
        if (dec.reason() != null && !dec.reason().isBlank()) sb.append("<br>").append(esc(dec.reason()));
        sb.append("</p>");
    }

    private static StringBuilder open() {
        return new StringBuilder("<html><body style='font-family:sans-serif;padding:6px'>");
    }

    static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }
}
