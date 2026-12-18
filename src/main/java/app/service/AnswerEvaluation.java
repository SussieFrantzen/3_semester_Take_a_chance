package app.service;

public record AnswerEvaluation(
        boolean correct,
        String explanation
) {}