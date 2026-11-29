package com.takenote.config;

import com.takenote.entity.*;
import com.takenote.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
public class SampleDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleDataLoader.class);

    private final SubjectRepository subjectRepository;
    private final NoteRepository noteRepository;
    private final FlashcardRepository flashcardRepository;
    private final QuizRepository quizRepository;

    public SampleDataLoader(SubjectRepository subjectRepository,
                            NoteRepository noteRepository,
                            FlashcardRepository flashcardRepository,
                            QuizRepository quizRepository) {
        this.subjectRepository = subjectRepository;
        this.noteRepository = noteRepository;
        this.flashcardRepository = flashcardRepository;
        this.quizRepository = quizRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (subjectRepository.count() > 0) {
            log.info("Sample data already present — skipping seed");
            return;
        }

        log.info("Seeding TakeNote sample data…");

        Subject cs = subjectRepository.save(Subject.builder()
                .name("Computer Science")
                .description("Algorithms, data structures, and system design fundamentals.")
                .color("#0D9488")
                .icon("cpu")
                .build());

        Subject history = subjectRepository.save(Subject.builder()
                .name("World History")
                .description("Major eras, civilizations, and turning points.")
                .color("#CA8A04")
                .icon("globe")
                .build());

        Subject language = subjectRepository.save(Subject.builder()
                .name("Japanese")
                .description("Vocabulary, grammar patterns, and reading practice.")
                .color("#2563EB")
                .icon("languages")
                .build());

        Note bigO = noteRepository.save(Note.builder()
                .subject(cs)
                .title("Big-O Cheat Sheet")
                .content("""
                        # Big-O Notation

                        | Complexity | Example |
                        |---|---|
                        | O(1) | Hash map lookup |
                        | O(log n) | Binary search |
                        | O(n) | Linear scan |
                        | O(n log n) | Merge sort |
                        | O(n²) | Nested loops |

                        Prefer **O(n log n)** or better for large inputs.
                        """)
                .tags("[\"algorithms\",\"complexity\"]")
                .isFavorite(true)
                .build());

        noteRepository.save(Note.builder()
                .subject(cs)
                .title("Binary Search Trees")
                .content("""
                        # BST Basics

                        - Left child < parent < right child
                        - Average search: O(log n)
                        - Worst case (skewed): O(n)

                        Balancing (AVL / Red-Black) keeps height logarithmic.
                        """)
                .tags("[\"trees\",\"data-structures\"]")
                .isFavorite(false)
                .build());

        noteRepository.save(Note.builder()
                .subject(history)
                .title("The Silk Road")
                .content("""
                        # The Silk Road

                        A network of trade routes connecting East Asia and the Mediterranean.

                        **Key goods:** silk, spices, paper, ideas (Buddhism, technologies).

                        Peak influence: Han dynasty through the Mongol Empire era.
                        """)
                .tags("[\"trade\",\"asia\"]")
                .isFavorite(true)
                .build());

        noteRepository.save(Note.builder()
                .subject(language)
                .title("て-form Uses")
                .content("""
                        # て-form

                        Common uses:
                        1. Connecting actions: 食べて、寝る
                        2. Request: 見てください
                        3. Progressive: 食べている
                        """)
                .tags("[\"grammar\",\"て-form\"]")
                .isFavorite(false)
                .build());

        Instant now = Instant.now();

        flashcardRepository.save(Flashcard.builder()
                .subject(cs)
                .note(bigO)
                .front("What is the average time complexity of binary search?")
                .back("O(log n)")
                .difficulty(2)
                .nextReviewAt(now)
                .build());

        flashcardRepository.save(Flashcard.builder()
                .subject(cs)
                .front("Name a stable O(n log n) sorting algorithm.")
                .back("Merge sort")
                .difficulty(3)
                .nextReviewAt(now)
                .build());

        flashcardRepository.save(Flashcard.builder()
                .subject(history)
                .front("What was the Silk Road primarily used for?")
                .back("Long-distance trade of goods and cultural exchange between East Asia and the Mediterranean.")
                .difficulty(2)
                .nextReviewAt(now)
                .build());

        flashcardRepository.save(Flashcard.builder()
                .subject(language)
                .front("How do you say \"please look\" using て-form?")
                .back("見てください")
                .difficulty(3)
                .nextReviewAt(now)
                .build());

        Quiz quiz = Quiz.builder()
                .subject(cs)
                .title("Algorithms Warm-up")
                .description("Quick check on complexity and sorting.")
                .build();

        quiz.addQuestion(QuizQuestion.builder()
                .question("Binary search requires a sorted array.")
                .options("[\"True\",\"False\"]")
                .correctAnswer("True")
                .explanation("Binary search halves a sorted search space each step.")
                .type(QuizQuestion.QuestionType.TRUE_FALSE)
                .build());

        quiz.addQuestion(QuizQuestion.builder()
                .question("Which complexity is typical for merge sort?")
                .options("[\"O(n)\",\"O(n log n)\",\"O(n²)\",\"O(1)\"]")
                .correctAnswer("O(n log n)")
                .explanation("Merge sort divides and conquers with linear merge cost.")
                .type(QuizQuestion.QuestionType.MULTIPLE_CHOICE)
                .build());

        quiz.addQuestion(QuizQuestion.builder()
                .question("A hash map average lookup is O(1).")
                .options("[\"True\",\"False\"]")
                .correctAnswer("True")
                .explanation("Average case with a good hash function and load factor.")
                .type(QuizQuestion.QuestionType.TRUE_FALSE)
                .build());

        quizRepository.save(quiz);

        log.info("Seeded {} subjects, {} notes, {} flashcards, {} quizzes",
                subjectRepository.count(),
                noteRepository.count(),
                flashcardRepository.count(),
                quizRepository.count());
    }
}
