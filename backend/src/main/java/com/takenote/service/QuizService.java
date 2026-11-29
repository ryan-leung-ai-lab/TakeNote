package com.takenote.service;

import com.takenote.dto.PageResponse;
import com.takenote.dto.QuizDtos;
import com.takenote.entity.Quiz;
import com.takenote.entity.QuizQuestion;
import com.takenote.entity.Subject;
import com.takenote.exception.BadRequestException;
import com.takenote.exception.ResourceNotFoundException;
import com.takenote.mapper.EntityMapper;
import com.takenote.repository.QuizRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class QuizService {

    private final QuizRepository quizRepository;
    private final SubjectService subjectService;
    private final EntityMapper mapper;

    public QuizService(QuizRepository quizRepository, SubjectService subjectService, EntityMapper mapper) {
        this.quizRepository = quizRepository;
        this.subjectService = subjectService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<QuizDtos.QuizSummary> list(Long subjectId, Pageable pageable) {
        var page = subjectId != null
                ? quizRepository.findBySubjectId(subjectId, pageable)
                : quizRepository.findAll(pageable);
        return PageResponse.from(page.map(mapper::toQuizSummary));
    }

    @Transactional(readOnly = true)
    public QuizDtos.QuizResponse get(Long id) {
        Quiz quiz = quizRepository.findByIdWithQuestions(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Quiz", id));
        return mapper.toQuizResponse(quiz);
    }

    public QuizDtos.QuizResponse create(QuizDtos.QuizRequest request) {
        Subject subject = subjectService.findEntity(request.subjectId());
        Quiz quiz = Quiz.builder()
                .subject(subject)
                .title(request.title().trim())
                .description(request.description())
                .build();

        if (request.questions() != null) {
            for (QuizDtos.QuestionRequest qr : request.questions()) {
                quiz.addQuestion(buildQuestion(qr));
            }
        }
        return mapper.toQuizResponse(quizRepository.save(quiz));
    }

    public QuizDtos.QuizResponse update(Long id, QuizDtos.QuizRequest request) {
        Quiz quiz = quizRepository.findByIdWithQuestions(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Quiz", id));
        Subject subject = subjectService.findEntity(request.subjectId());
        quiz.setSubject(subject);
        quiz.setTitle(request.title().trim());
        quiz.setDescription(request.description());
        quiz.getQuestions().clear();
        if (request.questions() != null) {
            for (QuizDtos.QuestionRequest qr : request.questions()) {
                quiz.addQuestion(buildQuestion(qr));
            }
        }
        return mapper.toQuizResponse(quizRepository.save(quiz));
    }

    public void delete(Long id) {
        if (!quizRepository.existsById(id)) {
            throw ResourceNotFoundException.of("Quiz", id);
        }
        quizRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public QuizDtos.QuizAttemptResult attempt(Long id, QuizDtos.QuizAttemptRequest request) {
        Quiz quiz = quizRepository.findByIdWithQuestions(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Quiz", id));
        if (quiz.getQuestions() == null || quiz.getQuestions().isEmpty()) {
            throw new BadRequestException("Quiz has no questions");
        }

        Map<Long, String> answers = request.answers();
        List<QuizDtos.QuestionResult> results = new ArrayList<>();
        int correctCount = 0;

        for (QuizQuestion q : quiz.getQuestions()) {
            String selected = answers.get(q.getId());
            boolean correct = selected != null
                    && selected.trim().equalsIgnoreCase(q.getCorrectAnswer().trim());
            if (correct) {
                correctCount++;
            }
            results.add(new QuizDtos.QuestionResult(
                    q.getId(),
                    selected,
                    q.getCorrectAnswer(),
                    correct,
                    q.getExplanation()
            ));
        }

        int total = quiz.getQuestions().size();
        double percent = total == 0 ? 0 : (correctCount * 100.0) / total;
        return new QuizDtos.QuizAttemptResult(quiz.getId(), total, correctCount, percent, results);
    }

    private QuizQuestion buildQuestion(QuizDtos.QuestionRequest qr) {
        return QuizQuestion.builder()
                .question(qr.question())
                .options(mapper.optionsToStorage(qr.options()))
                .correctAnswer(qr.correctAnswer())
                .explanation(qr.explanation())
                .type(qr.type())
                .build();
    }
}
