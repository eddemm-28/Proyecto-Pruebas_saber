package co.edu.unicauca.saberpro.reviews.domain.decision;

/** Arma la cadena en el orden de prioridad que pide RF-20. */
public final class DecisionChain {

    private DecisionChain() {
    }

    public static DecisionRule standard(double approvalThreshold) {
        DecisionRule first = new CriticalCriterionRule();
        first.then(new UnanimousRejectionRule())
                .then(new ScoreAndMajorityRule(approvalThreshold))
                .then(new AdminTieBreakRule());
        return first;
    }
}
