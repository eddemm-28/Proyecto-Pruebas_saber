package co.edu.unicauca.saberpro.questions.application.exception;

/** La versión que mandó el cliente ya no es la última (control optimista). */
public class StaleVersionException extends RuntimeException {

    public StaleVersionException() {
        super("La pregunta fue modificada por otra persona. Recargue e intente de nuevo.");
    }
}
