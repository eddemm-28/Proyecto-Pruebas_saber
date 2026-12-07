package co.edu.unicauca.saberpro.reviews.domain.decision;

import java.util.Optional;

/**
 * Patrón Chain of Responsibility (RF-20). Cada regla mira el resultado de la ronda y decide si
 * puede resolverla; si no, le pasa el caso a la siguiente. El orden de la cadena es el orden de
 * prioridad de las reglas, así que agregar o reordenar reglas no obliga a tocar las demás.
 */
public abstract class DecisionRule {

    private DecisionRule next;

    /** Enlaza la siguiente regla y la devuelve, para poder escribir a.then(b).then(c). */
    public DecisionRule then(DecisionRule next) {
        this.next = next;
        return next;
    }

    public final Decision decide(RoundResult result) {
        Optional<Decision> mine = evaluate(result);
        if (mine.isPresent()) {
            return mine.get();
        }
        if (next == null) {
            return new Decision(DecisionOutcome.PENDIENTE_ADMIN,
                    "Ninguna regla pudo decidir", "SIN_REGLA", result.averageScore());
        }
        return next.decide(result);
    }

    protected abstract Optional<Decision> evaluate(RoundResult result);

    public abstract String name();
}
