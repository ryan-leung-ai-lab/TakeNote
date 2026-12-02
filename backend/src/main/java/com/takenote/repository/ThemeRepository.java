package com.takenote.repository;

import com.takenote.entity.Theme;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ThemeRepository extends JpaRepository<Theme, Long> {

    List<Theme> findBySubjectIdOrderBySortOrderAscNameAsc(Long subjectId);

    Page<Theme> findBySubjectId(Long subjectId, Pageable pageable);

    Optional<Theme> findBySubjectIdAndNameIgnoreCase(Long subjectId, String name);

    boolean existsBySubjectIdAndNameIgnoreCase(Long subjectId, String name);

    long countBySubjectId(Long subjectId);
}
