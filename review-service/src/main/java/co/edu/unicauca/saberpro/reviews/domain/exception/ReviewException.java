package co.edu.unicauca.saberpro.reviews.domain.exception;

/** Error del negocio de revisión. El {@link Kind} le dice al adaptador web qué código HTTP usar. */
public class ReviewException extends RuntimeException {

    public enum Kind { VALIDATION, CONFLICT, NOT_FOUND, FORBIDDEN }

    private final Kind kind;

    public ReviewException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    public static ReviewException validation(String message) {
        return new ReviewException(Kind.VALIDATION, message);
    }

    public static ReviewException conflict(String message) {
        return new ReviewException(Kind.CONFLICT, message);
    }

    public static ReviewException notFound(String message) {
        return new ReviewException(Kind.NOT_FOUND, message);
    }

    public static ReviewException forbidden(String message) {
        return new ReviewException(Kind.FORBIDDEN, message);
    }
}
