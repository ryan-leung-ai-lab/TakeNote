package com.takenote.config;

import com.takenote.entity.*;
import com.takenote.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Optional;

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
        if (subjectRepository.count() == 0) {
            log.info("Seeding TakeNote sample data…");
            seedFresh();
        } else {
            log.info("Ensuring multi-topic sample notes per subject…");
            ensureTopicCatalog();
        }
        ensureSortOrders();

        log.info("Subjects={}, notes={}, flashcards={}, quizzes={}",
                subjectRepository.count(),
                noteRepository.count(),
                flashcardRepository.count(),
                quizRepository.count());
    }

    private void seedFresh() {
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

        seedCsTopics(cs);
        seedHistoryTopics(history);
        seedJapaneseTopics(language);
        seedFlashcardsAndQuiz(cs, history, language);
    }

    /** Top-up missing sample topics when subjects already exist (dev DB). */
    private void ensureTopicCatalog() {
        findSubject("Computer Science").ifPresent(this::seedCsTopics);
        findSubject("World History").ifPresent(this::seedHistoryTopics);
        findSubject("Japanese").ifPresent(this::seedJapaneseTopics);
    }

    private Optional<Subject> findSubject(String name) {
        return subjectRepository.findAll().stream()
                .filter(s -> name.equalsIgnoreCase(s.getName()))
                .findFirst();
    }

    private void seedCsTopics(Subject cs) {
        ensureNote(cs, "Big-O Cheat Sheet", """
                # Big-O Notation

                | Complexity | Example |
                |---|---|
                | O(1) | Hash map lookup |
                | O(log n) | Binary search |
                | O(n) | Linear scan |
                | O(n log n) | Merge sort |
                | O(n²) | Nested loops |

                Prefer **O(n log n)** or better for large inputs.
                """, "[\"algorithms\",\"complexity\"]", true);

        ensureNote(cs, "Binary Search Trees", """
                # BST Basics

                - Left child < parent < right child
                - Average search: O(log n)
                - Worst case (skewed): O(n)

                Balancing (AVL / Red-Black) keeps height logarithmic.
                """, "[\"trees\",\"data-structures\"]", false);

        ensureNote(cs, "Hash Maps", """
                # Hash Maps

                Average lookup/insert/delete: **O(1)**.

                Watch for:
                - Load factor and resizing
                - Collision strategies (chaining vs open addressing)
                - Hash quality
                """, "[\"hashing\",\"data-structures\"]", false);

        ensureNote(cs, "Graph Traversal", """
                # BFS vs DFS

                - **BFS** — shortest path in unweighted graphs; queue
                - **DFS** — components, topological ideas; stack/recursion

                Always track visited nodes to avoid cycles.
                """, "[\"graphs\",\"algorithms\"]", false);
    }

    private void seedHistoryTopics(Subject history) {
        ensureNote(history, "The Silk Road", """
                # The Silk Road

                A network of trade routes connecting East Asia and the Mediterranean.

                **Key goods:** silk, spices, paper, ideas (Buddhism, technologies).

                Peak influence: Han dynasty through the Mongol Empire era.
                """, "[\"trade\",\"asia\"]", true);

        ensureNote(history, "Roman Republic to Empire", """
                # Rome: Republic → Empire

                - Republic institutions (Senate, consuls)
                - Civil wars and rise of Augustus
                - Pax Romana and provincial administration
                """, "[\"rome\",\"politics\"]", false);

        ensureNote(history, "Age of Exploration", """
                # Age of Exploration

                Drivers: trade, technology (caravel, compass), rivalry.

                Outcomes: Atlantic world, Columbian Exchange, colonial empires.
                """, "[\"exploration\",\"global\"]", false);

        ensureNote(history, "Industrial Revolution", """
                # Industrial Revolution

                - Steam power, factories, urbanization
                - Labor and social change
                - Global economic shifts in the 18th–19th centuries
                """, "[\"industry\",\"modern\"]", false);
    }

    private void seedJapaneseTopics(Subject language) {
        ensureNote(language, "て-form Uses", """
                # て-form

                Common uses:
                1. Connecting actions: 食べて、寝る
                2. Request: 見てください
                3. Progressive: 食べている
                """, "[\"grammar\",\"て-form\"]", false);

        ensureNote(language, "Particles は vs が", """
                # は vs が

                - **は** — topic marker (“as for…”)
                - **が** — subject / new information / emphasis

                Example: 象は鼻が長い。
                """, "[\"grammar\",\"particles\"]", true);

        ensureNote(language, "Keigo Basics", """
                # Keigo Basics

                - 丁寧語 — polite (です／ます)
                - 尊敬語 — honorific (toward others)
                - 謙譲語 — humble (toward yourself)
                """, "[\"keigo\",\"politeness\"]", false);

        ensureNote(language, "Counters", """
                # Common Counters

                - つ — general small objects
                - 人（にん） — people
                - 本（ほん） — long thin objects
                - 枚（まい） — flat objects
                """, "[\"vocabulary\",\"counters\"]", false);
    }

    /** Assign sequential sortOrder when notes still share the default 0. */
    private void ensureSortOrders() {
        for (Subject subject : subjectRepository.findAll()) {
            // Page.getContent() may be unmodifiable — copy before sort
            var notes = new ArrayList<>(
                    noteRepository.findBySubjectId(subject.getId(), org.springframework.data.domain.Pageable.unpaged())
                            .getContent());
            if (notes.size() <= 1) continue;
            boolean allZero = notes.stream().allMatch(n -> n.getSortOrder() == 0);
            if (!allZero) continue;
            notes.sort((a, b) -> a.getTitle().compareToIgnoreCase(b.getTitle()));
            int i = 0;
            for (Note note : notes) {
                note.setSortOrder(i * 10);
                noteRepository.save(note);
                i++;
            }
        }
    }

    private void ensureNote(Subject subject, String title, String content, String tagsJson, boolean favorite) {
        if (noteRepository.existsBySubjectIdAndTitle(subject.getId(), title)) {
            return;
        }
        int nextOrder = (int) noteRepository.countBySubjectId(subject.getId()) * 10;
        noteRepository.save(Note.builder()
                .subject(subject)
                .title(title)
                .content(content)
                .tags(tagsJson)
                .isFavorite(favorite)
                .pinned(false)
                .sortOrder(nextOrder)
                .build());
    }

    private void seedFlashcardsAndQuiz(Subject cs, Subject history, Subject language) {
        Instant now = Instant.now();

        Note bigO = noteRepository.findBySubjectId(cs.getId(), org.springframework.data.domain.Pageable.unpaged())
                .getContent().stream()
                .filter(n -> "Big-O Cheat Sheet".equals(n.getTitle()))
                .findFirst()
                .orElse(null);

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
    }
}
