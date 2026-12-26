package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.entity.PrerequisiteHistoryEntry;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PrerequisiteHistoryRepository extends JpaRepository<PrerequisiteHistoryEntry, Long> {

    List<PrerequisiteHistoryEntry> findByPlanIdOrderByOccurredAtDescIdDesc(Long planId);

    @Query("""
            select h from PrerequisiteHistoryEntry h
            where h.programSubjectId = :programSubjectId or h.prerequisiteProgramSubjectId = :programSubjectId
            order by h.occurredAt desc, h.id desc
            """)
    List<PrerequisiteHistoryEntry> findByProgramSubjectInvolved(@Param("programSubjectId") Long programSubjectId);
}
