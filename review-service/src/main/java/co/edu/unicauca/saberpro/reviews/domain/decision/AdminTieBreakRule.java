package co.edu.unicauca.saberpro.reviews.domain.decision;

import java.util.Locale;
import java.util.Optional;

/** 4. Último eslabón: empate o puntaje bajo con mayoría a favor. Lo decide el administrador. */
public class AdminTieBreakRule extends DecisionRule {

    @Override
    protected Optional<Decision> evaluate(RoundResult r) {
        return Optional.of(new Decision(DecisionOutcome.PENDIENTE_ADMIN,
                String.format(Locale.ROOT, "Sin consenso (promedio %.2f, %d de %d a favor)", r.averageScore(),
                        r.approvals(), r.evaluations().size()), name(), r.averageScore()));
    }

    @Override
    public String name() {
        return "DESEMPATE_ADMIN";
    }
}
