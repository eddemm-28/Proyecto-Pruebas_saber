package co.edu.unicauca.saberpro.reviews.domain.decision;

/**
 * Resultado de aplicar las reglas de RF-20.
 *
 * @param rule nombre de la regla que tomó la decisión (queda en el historial)
 */
public record Decision(DecisionOutcome outcome, String reason, String rule, double averageScore) {
}
