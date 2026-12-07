package co.edu.unicauca.saberpro.events;

/** Nombres de los eventos de dominio (Corte 2 y Corte 3). */
public final class EventTypes {

    public static final String PREGUNTA_PUBLICADA = "PreguntaPublicada";
    public static final String PREGUNTA_ARCHIVADA = "PreguntaArchivada";
    public static final String SIMULACRO_FINALIZADO = "SimulacroFinalizado";
    public static final String PREGUNTA_ENVIADA_A_REVISION = "PreguntaEnviadaARevision";
    public static final String REVISION_INICIADA = "RevisionIniciada";
    public static final String REVISION_COMPLETADA = "RevisionCompletada";

    private EventTypes() {
    }
}
