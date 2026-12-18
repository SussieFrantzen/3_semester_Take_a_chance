package app.dtos;

import java.util.List;

public record QuestionCardDTO(
        String question,
        List<String> answers,
        String difficulty
) {
}