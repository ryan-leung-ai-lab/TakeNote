package com.takenote.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.takenote.dto.*;
import com.takenote.entity.*;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class EntityMapper {

    private final ObjectMapper objectMapper;

    public EntityMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public SubjectDtos.SubjectResponse toSubjectResponse(Subject subject, long noteCount, long flashcardCount,
                                                         Instant lastActivityAt) {
        return new SubjectDtos.SubjectResponse(
                subject.getId(),
                subject.getName(),
                subject.getDescription(),
                subject.getColor(),
                subject.getIcon(),
                subject.getCreatedAt(),
                subject.getUpdatedAt(),
                noteCount,
                flashcardCount,
                lastActivityAt
        );
    }

    public SubjectDtos.SubjectSummary toSubjectSummary(Subject subject) {
        return new SubjectDtos.SubjectSummary(
                subject.getId(),
                subject.getName(),
                subject.getColor(),
                subject.getIcon()
        );
    }

    public NoteDtos.NoteResponse toNoteResponse(Note note) {
        return new NoteDtos.NoteResponse(
                note.getId(),
                note.getSubject().getId(),
                note.getSubject().getName(),
                note.getTheme() != null ? note.getTheme().getId() : null,
                note.getTheme() != null ? note.getTheme().getName() : null,
                note.getTitle(),
                note.getContent(),
                parseTags(note.getTags()),
                note.isFavorite(),
                note.isPinned(),
                note.getSortOrder(),
                note.getCreatedAt(),
                note.getUpdatedAt()
        );
    }

    public NoteDtos.NoteSummary toNoteSummary(Note note) {
        return new NoteDtos.NoteSummary(
                note.getId(),
                note.getSubject().getId(),
                note.getTheme() != null ? note.getTheme().getId() : null,
                note.getTheme() != null ? note.getTheme().getName() : null,
                note.getTitle(),
                parseTags(note.getTags()),
                note.isFavorite(),
                note.isPinned(),
                note.getSortOrder(),
                note.getUpdatedAt()
        );
    }

    public FlashcardDtos.FlashcardResponse toFlashcardResponse(Flashcard flashcard) {
        return new FlashcardDtos.FlashcardResponse(
                flashcard.getId(),
                flashcard.getSubject().getId(),
                flashcard.getNote() != null ? flashcard.getNote().getId() : null,
                flashcard.getFront(),
                flashcard.getBack(),
                flashcard.getDifficulty(),
                flashcard.getLastReviewedAt(),
                flashcard.getNextReviewAt(),
                flashcard.getCreatedAt()
        );
    }

    public QuizDtos.QuestionResponse toQuestionResponse(QuizQuestion q) {
        return new QuizDtos.QuestionResponse(
                q.getId(),
                q.getQuestion(),
                parseJsonList(q.getOptions()),
                q.getCorrectAnswer(),
                q.getExplanation(),
                q.getType()
        );
    }

    public QuizDtos.QuizResponse toQuizResponse(Quiz quiz) {
        List<QuizDtos.QuestionResponse> questions = quiz.getQuestions() == null
                ? List.of()
                : quiz.getQuestions().stream().map(this::toQuestionResponse).collect(Collectors.toList());
        return new QuizDtos.QuizResponse(
                quiz.getId(),
                quiz.getSubject().getId(),
                quiz.getSubject().getName(),
                quiz.getTitle(),
                quiz.getDescription(),
                quiz.getCreatedAt(),
                questions
        );
    }

    public QuizDtos.QuizSummary toQuizSummary(Quiz quiz) {
        int count = quiz.getQuestions() == null ? 0 : quiz.getQuestions().size();
        return new QuizDtos.QuizSummary(
                quiz.getId(),
                quiz.getSubject().getId(),
                quiz.getTitle(),
                quiz.getDescription(),
                count,
                quiz.getCreatedAt()
        );
    }

    public String tagsToStorage(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(tags);
        } catch (JsonProcessingException e) {
            return tags.stream().collect(Collectors.joining(","));
        }
    }

    public String optionsToStorage(List<String> options) {
        try {
            return objectMapper.writeValueAsString(options == null ? List.of() : options);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    public List<String> parseTags(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyList();
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("[")) {
            return parseJsonList(trimmed);
        }
        return Arrays.stream(trimmed.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(ArrayList::new));
    }

    public List<String> parseJsonList(String raw) {
        if (raw == null || raw.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(raw, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            return Collections.emptyList();
        }
    }
}
