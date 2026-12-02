package com.takenote.repository;

import com.takenote.entity.Note;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NoteRepository extends JpaRepository<Note, Long> {

    Page<Note> findBySubjectId(Long subjectId, Pageable pageable);

    Page<Note> findByThemeId(Long themeId, Pageable pageable);

    Page<Note> findByIsFavoriteTrue(Pageable pageable);

    long countBySubjectId(Long subjectId);

    long countByThemeId(Long themeId);

    boolean existsBySubjectIdAndTitle(Long subjectId, String title);

    boolean existsByThemeIdAndTitle(Long themeId, String title);

    @Query("""
            SELECT n FROM Note n
            WHERE LOWER(n.title) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(n.content) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(COALESCE(n.tags, '')) LIKE LOWER(CONCAT('%', :q, '%'))
            """)
    List<Note> search(@Param("q") String query);

    @Query("SELECT MAX(n.updatedAt) FROM Note n WHERE n.subject.id = :subjectId")
    java.time.Instant findLatestUpdatedAtBySubjectId(@Param("subjectId") Long subjectId);
}
