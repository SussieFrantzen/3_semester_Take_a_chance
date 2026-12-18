
package app.service;

import app.entities.Player;
import app.entities.QuestionCard;
import app.exeption.ApiException;

import java.math.BigDecimal;
import java.util.Locale;

public class QuestionAnswerService {

    public AnswerResult checkAnswer(
            Player player,
            QuestionCard questionCard,
            String playerAnswer
    ) {

        if (player == null || questionCard == null) {
            throw new IllegalArgumentException(
                    "Spiller og spørgsmål skal angives."
            );
        }

        if (playerAnswer == null || playerAnswer.isBlank()) {
            throw new ApiException(400, "Du skal indtaste et svar.");
        }

        if (questionCard.getAnswers() == null
                || questionCard.getAnswers().isEmpty()) {
            throw new IllegalStateException(
                    "Spørgsmålet mangler korrekte svar."
            );
        }

        String normalizedPlayerAnswer =
                normalizeAnswer(playerAnswer);

        boolean correct = questionCard.getAnswers()
                .stream()
                .filter(answer -> answer != null && !answer.isBlank())
                .anyMatch(answer ->
                        answersMatch(
                                normalizedPlayerAnswer,
                                normalizeAnswer(answer)
                        )
                );

        if (correct) {
            int points = calculatePoints(questionCard);
            player.addPoints(points);

            return new AnswerResult(
                    true,
                    String.join(", ", questionCard.getAnswers()),
                    "Korrekt! Du får " + points + " point.",
                    points
            );
        }

        return new AnswerResult(
                false,
                String.join(", ", questionCard.getAnswers()),
                "Det var desværre forkert!",
                0
        );
    }

    private String normalizeAnswer(String answer) {
        return answer.strip()
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", "")
                .replace(',', '.');
    }

    private boolean answersMatch(
            String playerAnswer,
            String correctAnswer
    ) {

        if (playerAnswer.equals(correctAnswer)) {
            return true;
        }

        // Sammenlign numeriske værdier.
        try {
            BigDecimal playerNumber =
                    new BigDecimal(playerAnswer);

            BigDecimal correctNumber =
                    new BigDecimal(correctAnswer);

            return playerNumber.compareTo(correctNumber) == 0;

        } catch (NumberFormatException e) {
            return false;
        }
    }

    private int calculatePoints(QuestionCard questionCard) {
        return switch (questionCard.getDifficulty()
                .toLowerCase(Locale.ROOT)) {
            case "meget let" -> 1;
            case "let" -> 2;
            case "middel" -> 3;
            case "svær" -> 4;
            default -> 1;
        };
    }
}
