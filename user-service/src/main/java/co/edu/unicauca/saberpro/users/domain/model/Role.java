package co.edu.unicauca.saberpro.users.domain.model;

/** Roles del sistema (RF-03). El coordinador se modela como DOCENTE. */
public enum Role {
    ADMINISTRADOR("Administrador"),
    AUTOR("Autor de preguntas"),
    REVISOR("Revisor"),
    DOCENTE("Docente / Coordinador"),
    ESTUDIANTE("Estudiante");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
