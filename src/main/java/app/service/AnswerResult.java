package app.service;

public record AnswerResult(
        boolean correct,
        String correctAnswer,
        String message,
        int pointsAwarded
) {}