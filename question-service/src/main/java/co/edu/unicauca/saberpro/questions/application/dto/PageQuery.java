package co.edu.unicauca.saberpro.questions.application.dto;

/** Página pedida; el orden siempre es por última modificación, de la más reciente a la más vieja. */
public record PageQuery(int page, int size) {

    public PageQuery {
        page = Math.max(page, 0);
        size = Math.min(Math.max(size, 1), 100);
    }
}
