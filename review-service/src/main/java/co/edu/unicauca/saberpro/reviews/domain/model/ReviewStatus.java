package co.edu.unicauca.saberpro.reviews.domain.model;

/** Estados de una ronda de revisión. */
public enum ReviewStatus {
    /** Llegó la pregunta y está esperando que el administrador asigne revisores. */
    PENDIENTE_ASIGNACION("Pendiente de asignación"),
    /** Hay revisores asignados y faltan evaluaciones. */
    EN_CURSO("En curso"),
    /** Las reglas automáticas no alcanzaron para decidir: decide el administrador (RF-20). */
    PENDIENTE_DECISION("Pendiente de decisión del administrador"),
    APROBADA("Aprobada"),
    RECHAZADA("Rechazada");

    private final String displayName;

    ReviewStatus(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public boolean isClosed() {
        return this == APROBADA || this == RECHAZADA;
    }
}
