package co.edu.unicauca.saberpro.reviews.domain.form;

/**
 * Un criterio del formulario de evaluación. Se califica de 1 a 5.
 *
 * @param critical si es crítico y queda en 2 o menos, la pregunta se rechaza sin importar el resto
 */
public record Criterion(String code, String description, boolean critical) {
}
