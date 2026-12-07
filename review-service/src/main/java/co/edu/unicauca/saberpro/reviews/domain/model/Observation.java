package co.edu.unicauca.saberpro.reviews.domain.model;

/**
 * RF-18: observación de un revisor sobre una parte concreta de la pregunta.
 */
public record Observation(Field field, Severity severity, String text) {

    public enum Field {
        CONTEXTO, ENUNCIADO, OPCION_A, OPCION_B, OPCION_C, OPCION_D, RESPUESTA_CORRECTA, JUSTIFICACION,
        BIBLIOGRAFIA, CLASIFICACION, MULTIMEDIA, GENERAL
    }

    public enum Severity {
        MENOR, MAYOR, CRITICA
    }

    public Observation {
        if (field == null) {
            field = Field.GENERAL;
        }
        if (severity == null) {
            severity = Severity.MENOR;
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("La observación no puede estar vacía");
        }
        text = text.trim();
        if (text.length() > 1000) {
            throw new IllegalArgumentException("La observación no puede pasar de 1000 caracteres");
        }
    }
}
