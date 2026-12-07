package co.edu.unicauca.saberpro.users.domain.exception;

import java.util.List;

/** Error de negocio del servicio de usuarios. El adaptador web lo traduce a un codigo HTTP segun el tipo. */
public class UserException extends RuntimeException {

    public enum Kind { VALIDATION, CONFLICT, NOT_FOUND, UNAUTHORIZED, FORBIDDEN, UNAVAILABLE }

    private final Kind kind;
    private final List<String> errors;

    public UserException(Kind kind, String message) {
        this(kind, message, List.of());
    }

    public UserException(Kind kind, String message, List<String> errors) {
        super(message);
        this.kind = kind;
        this.errors = List.copyOf(errors);
    }

    public static UserException notFound(String m) { return new UserException(Kind.NOT_FOUND, m); }
    public static UserException conflict(String m) { return new UserException(Kind.CONFLICT, m); }
    public static UserException unauthorized(String m) { return new UserException(Kind.UNAUTHORIZED, m); }
    public static UserException forbidden(String m) { return new UserException(Kind.FORBIDDEN, m); }
    public static UserException validation(List<String> errors) {
        return new UserException(Kind.VALIDATION, "La solicitud tiene errores de validación", errors);
    }

    public Kind kind() { return kind; }
    public List<String> errors() { return errors; }
}
