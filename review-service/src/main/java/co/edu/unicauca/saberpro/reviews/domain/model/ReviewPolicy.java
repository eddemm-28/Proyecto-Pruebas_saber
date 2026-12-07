package co.edu.unicauca.saberpro.reviews.domain.model;

/**
 * Parámetros de la revisión por pares. Vienen de la configuración (review.*) para que se puedan
 * ajustar sin recompilar.
 *
 * @param approvalThreshold promedio mínimo (de 1 a 5) para aprobar por la regla de puntaje
 */
public record ReviewPolicy(int minReviewers, int maxReviewers, double approvalThreshold) {

    public ReviewPolicy {
        if (minReviewers < 1 || maxReviewers < minReviewers) {
            throw new IllegalArgumentException("Rango de revisores inválido");
        }
        if (approvalThreshold < 1 || approvalThreshold > 5) {
            throw new IllegalArgumentException("El umbral debe estar entre 1 y 5");
        }
    }

    public static ReviewPolicy defaults() {
        return new ReviewPolicy(2, 3, 3.5);
    }
}
