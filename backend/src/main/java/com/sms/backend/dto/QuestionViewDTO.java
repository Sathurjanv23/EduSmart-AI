package com.sms.backend.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.sms.backend.model.Question;

/**
 * Safe view DTO for Question entities.
 * Strips answer keys when returned to students or parents.
 */
public record QuestionViewDTO(
        String id,
        String examId,
        String questionText,
        String questionType,
        List<String> options,
        String correctAnswer,
        Integer marks,
        String difficulty,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static QuestionViewDTO from(Question question, boolean includeAnswerKey) {
        return new QuestionViewDTO(
                question.getId(),
                question.getExamId(),
                question.getQuestionText(),
                question.getQuestionType(),
                question.getOptions(),
                includeAnswerKey ? question.getCorrectAnswer() : null,
                question.getMarks(),
                question.getDifficulty(),
                question.getCreatedAt(),
                question.getUpdatedAt()
        );
    }
}
