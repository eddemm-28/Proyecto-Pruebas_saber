package co.edu.unicauca.saberpro.reviews.domain.form;

import java.util.ArrayList;
import java.util.List;

/**
 * Patrón Factory Method (RF-17). Esta clase es el creador abstracto: arma la parte del
 * formulario que comparten todos los tipos de pregunta y delega en las subclases la creación de
 * los criterios propios de cada tipo ({@link #createSpecificCriteria()}).
 *
 * <p>Para soportar un tipo de pregunta nuevo se agrega una subclase y se registra en
 * {@link EvaluationForms}; no hay que tocar el servicio ni las reglas de decisión.</p>
 */
public abstract class EvaluationFormFactory {

    /** Arma el formulario completo: criterios comunes + los que fabrica la subclase. */
    public final EvaluationForm createForm() {
        List<Criterion> criteria = new ArrayList<>(commonCriteria());
        criteria.addAll(createSpecificCriteria());
        return new EvaluationForm(questionType(), formName(), criteria);
    }

    /** El método fábrica. */
    protected abstract List<Criterion> createSpecificCriteria();

    public abstract String questionType();

    protected abstract String formName();

    private static List<Criterion> commonCriteria() {
        return List.of(
                new Criterion("CORRECCION_CONCEPTUAL", "La respuesta marcada como correcta es realmente correcta", true),
                new Criterion("CLARIDAD_ENUNCIADO", "El enunciado es claro y no es ambiguo", false),
                new Criterion("DISTRACTORES", "Los distractores son plausibles y ninguno es también correcto", true),
                new Criterion("JUSTIFICACION", "La justificación explica por qué la respuesta es correcta", false),
                new Criterion("ALINEACION_COMPETENCIA", "La pregunta evalúa la competencia y el tema declarados", false),
                new Criterion("REDACCION", "Ortografía, redacción y formato del examen Saber Pro", false));
    }
}
