package com.takenote.repository;

import com.takenote.entity.Flashcard;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface FlashcardRepository extends JpaRepository<Flashcard, Long> {

    Page<Flashcard> findBySubjectId(Long subjectId, Pageable pageable);

    long countBySubjectId(Long subjectId);

    @Query("""
            SELECT f FROM Flashcard f
            WHERE f.subject.id = :subjectId
              AND (f.nextReviewAt IS NULL OR f.nextReviewAt <= :now)
            """)
    List<Flashcard> findDueForReview(@Param("subjectId") Long subjectId, @Param("now") Instant now);

    @Query("""
            SELECT f FROM Flashcard f
            WHERE f.nextReviewAt IS NULL OR f.nextReviewAt <= :now
            """)
    List<Flashcard> findAllDueForReview(@Param("now") Instant now);

    @Query("""
            SELECT f FROM Flashcard f
            WHERE LOWER(f.front) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(f.back) LIKE LOWER(CONCAT('%', :q, '%'))
            """)
    List<Flashcard> search(@Param("q") String query);

    @Query("SELECT MAX(COALESCE(f.lastReviewedAt, f.createdAt)) FROM Flashcard f WHERE f.subject.id = :subjectId")
    Instant findLatestActivityBySubjectId(@Param("subjectId") Long subjectId);
}
