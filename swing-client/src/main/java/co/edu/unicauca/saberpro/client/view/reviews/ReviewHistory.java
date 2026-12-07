package co.edu.unicauca.saberpro.client.view.reviews;

import co.edu.unicauca.saberpro.client.model.Dtos;

import java.awt.Component;
import java.util.List;

/** Punto de entrada público para que el banco de preguntas muestre las rondas de una pregunta. */
public final class ReviewHistory {

    private ReviewHistory() {
    }

    public static void show(Component parent, String questionCode, List<Dtos.RoundHistory> rounds) {
        ReviewText.show(parent, "Historial de revisión · " + questionCode, ReviewText.history(rounds));
    }
}
