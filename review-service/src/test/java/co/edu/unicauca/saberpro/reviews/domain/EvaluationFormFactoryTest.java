package co.edu.unicauca.saberpro.reviews.domain;

import co.edu.unicauca.saberpro.reviews.domain.exception.ReviewException;
import co.edu.unicauca.saberpro.reviews.domain.form.Criterion;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForm;
import co.edu.unicauca.saberpro.reviews.domain.form.EvaluationForms;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static co.edu.unicauca.saberpro.reviews.TestData.allScores;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvaluationFormFactoryTest {

    private final EvaluationForms forms = EvaluationForms.standard();

    @Test
    void cadaTipoTieneLosCriteriosComunesMasLosSuyos() {
        EvaluationForm mc = forms.forType("MULTIPLE_CHOICE");
        EvaluationForm caso = forms.forType("CASE");
        EvaluationForm multimedia = forms.forType("MULTIMEDIA");

        assertEquals(7, mc.criteria().size());
        assertEquals(8, caso.criteria().size());
        assertEquals(8, multimedia.criteria().size());
        assertTrue(caso.criteria().stream().anyMatch(c -> c.code().equals("PERTINENCIA_CASO") && c.critical()));
        assertTrue(multimedia.criteria().stream().map(Criterion::code).anyMatch("RECURSO_NECESARIO"::equals));
        // los comunes están en todos
        assertTrue(mc.criteria().stream().map(Criterion::code).anyMatch("CORRECCION_CONCEPTUAL"::equals));
    }

    @Test
    void tipoDesconocidoNoTieneFormulario() {
        assertThrows(ReviewException.class, () -> forms.forType("VERDADERO_FALSO"));
    }

    @Test
    void validaPuntajesFaltantesFueraDeRangoYDesconocidos() {
        EvaluationForm form = forms.forType("MULTIPLE_CHOICE");
        assertTrue(form.validate(allScores(form, 4)).isEmpty());

        Map<String, Integer> malos = new HashMap<>(allScores(form, 4));
        malos.remove("REDACCION");
        malos.put("CLARIDAD_ENUNCIADO", 9);
        malos.put("INVENTADO", 3);
        assertEquals(3, form.validate(malos).size());
    }
}
