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

/**
 * Seeds Subject → Theme → Topic sample catalog.
 */
@Component
public class SampleDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleDataLoader.class);

    private final SubjectRepository subjectRepository;
    private final ThemeRepository themeRepository;
    private final NoteRepository noteRepository;
    private final FlashcardRepository flashcardRepository;
    private final QuizRepository quizRepository;

    public SampleDataLoader(SubjectRepository subjectRepository,
                            ThemeRepository themeRepository,
                            NoteRepository noteRepository,
                            FlashcardRepository flashcardRepository,
                            QuizRepository quizRepository) {
        this.subjectRepository = subjectRepository;
        this.themeRepository = themeRepository;
        this.noteRepository = noteRepository;
        this.flashcardRepository = flashcardRepository;
        this.quizRepository = quizRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (subjectRepository.count() == 0) {
            log.info("Seeding TakeNote sample data (Subject → Theme → Topic)…");
            seedFresh();
        } else {
            log.info("Ensuring theme/topic sample catalog…");
            ensureCatalog();
        }
        ensureThemesForExistingSubjects();
        ensureNotesHaveThemes();
        ensureSortOrders();

        log.info("Subjects={}, themes={}, topics={}, flashcards={}, quizzes={}",
                subjectRepository.count(),
                themeRepository.count(),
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

        Subject physics = subjectRepository.save(Subject.builder()
                .name("Physics")
                .description("Mechanics and fundamental laws of motion.")
                .color("#7C3AED")
                .icon("atom")
                .build());

        seedCs(cs);
        seedHistory(history);
        seedJapanese(language);
        seedPhysics(physics);
        seedFlashcardsAndQuiz(cs, history, language);
    }

    private void ensureCatalog() {
        findSubject("Computer Science").ifPresent(this::seedCs);
        findSubject("World History").ifPresent(this::seedHistory);
        findSubject("Japanese").ifPresent(this::seedJapanese);
        findSubject("Physics").ifPresentOrElse(this::seedPhysics, () -> {
            Subject physics = subjectRepository.save(Subject.builder()
                    .name("Physics")
                    .description("Mechanics and fundamental laws of motion.")
                    .color("#7C3AED")
                    .icon("atom")
                    .build());
            seedPhysics(physics);
        });
    }

    private Optional<Subject> findSubject(String name) {
        return subjectRepository.findAll().stream()
                .filter(s -> name.equalsIgnoreCase(s.getName()))
                .findFirst();
    }

    private Theme ensureTheme(Subject subject, String name, int sortOrder) {
        return themeRepository.findBySubjectIdAndNameIgnoreCase(subject.getId(), name)
                .orElseGet(() -> themeRepository.save(Theme.builder()
                        .subject(subject)
                        .name(name)
                        .sortOrder(sortOrder)
                        .build()));
    }

    private void seedCs(Subject cs) {
        Theme algorithms = ensureTheme(cs, "Algorithms", 0);
        Theme structures = ensureTheme(cs, "Data Structures", 10);

        ensureTopic(algorithms, "Big-O Cheat Sheet", """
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

        ensureTopic(algorithms, "Graph Traversal", """
                # Graph Traversal

                - **BFS** — shortest path in unweighted graphs
                - **DFS** — cycle detection, topological ideas

                Track visited nodes to avoid infinite loops.
                """, "[\"graphs\",\"algorithms\"]", false);

        ensureTopic(structures, "Binary Search Trees", """
                # BST Basics

                - Left child < parent < right child
                - Average search: O(log n)
                - Worst case (skewed): O(n)

                Balancing (AVL / Red-Black) keeps height logarithmic.
                """, "[\"trees\",\"data-structures\"]", false);

        ensureTopic(structures, "Hash Maps", """
                # Hash Maps

                Average lookup **O(1)** with a good hash and load factor.
                Collisions: chaining or open addressing.
                """, "[\"hashing\",\"data-structures\"]", false);

        ensureTopic(structures, "Sharp PDF Font Check", """
                # Solving quadratics

                The solutions of $ax^2+bx+c=0$ are given by:

                $$
                x = \\frac{-b \\pm \\sqrt{b^{2}-4ac}}{2a}
                $$

                Inline check: $E=mc^2$.
                """, "[\"math\",\"export\"]", false);
    }

    private void seedHistory(Subject history) {
        Theme ancient = ensureTheme(history, "Ancient World", 0);
        Theme earlyModern = ensureTheme(history, "Early Modern", 10);

        ensureTopic(ancient, "Roman Republic to Empire", """
                # Rome

                From republic checks-and-balances to imperial centralization.
                Key tensions: land, armies, and succession.
                """, "[\"rome\",\"ancient\"]", false);

        ensureTopic(ancient, "The Silk Road", """
                # The Silk Road

                Long-distance trade and cultural exchange linking East Asia and the Mediterranean.
                """, "[\"trade\",\"ancient\"]", false);

        ensureTopic(earlyModern, "Age of Exploration", """
                # Age of Exploration

                Drivers: trade, technology (caravel, compass), rivalry.

                Outcomes: Atlantic world, Columbian Exchange, colonial empires.
                """, "[\"exploration\",\"early-modern\"]", true);

        ensureTopic(earlyModern, "Industrial Revolution", """
                # Industrial Revolution

                Energy, factories, urbanization, and new class structures.
                """, "[\"industry\",\"early-modern\"]", false);
    }

    private void seedJapanese(Subject language) {
        Theme grammar = ensureTheme(language, "Grammar", 0);
        Theme vocabulary = ensureTheme(language, "Vocabulary", 10);

        ensureTopic(grammar, "て-form Uses", """
                # て-form

                Connect actions, make requests (てください), and express ongoing state (ている).
                """, "[\"grammar\",\"て-form\"]", true);

        ensureTopic(grammar, "Particles は vs が", """
                # は vs が

                は marks topic; が often marks the subject of new or focused information.
                """, "[\"grammar\",\"particles\"]", false);

        ensureTopic(grammar, "Keigo Basics", """
                # Keigo

                - 丁寧語 — polite
                - 尊敬語 — honorific (toward others)
                - 謙譲語 — humble (toward yourself)
                """, "[\"keigo\",\"politeness\"]", false);

        ensureTopic(vocabulary, "Counters", """
                # Common Counters

                - つ — general small objects
                - 人（にん） — people
                - 本（ほん） — long thin objects
                - 枚（まい） — flat objects
                """, "[\"vocabulary\",\"counters\"]", false);
    }

    private void seedPhysics(Subject physics) {
        Theme force = ensureTheme(physics, "Force", 0);
        Theme energy = ensureTheme(physics, "Energy", 10);

        ensureTopic(force, "Newton's First Law", """
                # Newton's First Law

                An object at rest stays at rest, and an object in motion stays in motion
                at constant velocity, unless acted on by a net external force.

                Also called the law of inertia.
                """, "[\"force\",\"newton\"]", true);

        ensureTopic(force, "Newton's Second Law", """
                # Newton's Second Law

                $$
                F = ma
                $$

                Net force equals mass times acceleration.
                """, "[\"force\",\"newton\"]", false);

        ensureTopic(energy, "Kinetic Energy", """
                # Kinetic Energy

                $$
                KE = \\tfrac{1}{2}mv^2
                $$
                """, "[\"energy\"]", false);
    }

    private void ensureThemesForExistingSubjects() {
        for (Subject subject : subjectRepository.findAll()) {
            if (themeRepository.countBySubjectId(subject.getId()) == 0) {
                ensureTheme(subject, "General", 0);
            }
        }
    }

    private void ensureNotesHaveThemes() {
        Theme fallback = null;
        for (Note note : noteRepository.findAll()) {
            if (note.getTheme() != null) continue;
            Theme theme = themeRepository.findBySubjectIdOrderBySortOrderAscNameAsc(note.getSubject().getId())
                    .stream()
                    .findFirst()
                    .orElseGet(() -> ensureTheme(note.getSubject(), "General", 0));
            note.setTheme(theme);
            noteRepository.save(note);
            fallback = theme;
        }
        if (fallback != null) {
            log.info("Assigned missing themes to legacy topics");
        }
    }

    private void ensureSortOrders() {
        for (Theme theme : themeRepository.findAll()) {
            var notes = new ArrayList<>(
                    noteRepository.findByThemeId(theme.getId(), org.springframework.data.domain.Pageable.unpaged())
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

    private void ensureTopic(Theme theme, String title, String content, String tagsJson, boolean favorite) {
        if (noteRepository.existsByThemeIdAndTitle(theme.getId(), title)
                || noteRepository.existsBySubjectIdAndTitle(theme.getSubject().getId(), title)) {
            // Attach theme if an older subject-scoped topic exists without one
            noteRepository.findBySubjectId(theme.getSubject().getId(), org.springframework.data.domain.Pageable.unpaged())
                    .getContent().stream()
                    .filter(n -> title.equals(n.getTitle()))
                    .findFirst()
                    .ifPresent(n -> {
                        if (n.getTheme() == null || !n.getTheme().getId().equals(theme.getId())) {
                            n.setTheme(theme);
                            noteRepository.save(n);
                        }
                    });
            return;
        }
        int nextOrder = (int) noteRepository.countByThemeId(theme.getId()) * 10;
        noteRepository.save(Note.builder()
                .subject(theme.getSubject())
                .theme(theme)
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
