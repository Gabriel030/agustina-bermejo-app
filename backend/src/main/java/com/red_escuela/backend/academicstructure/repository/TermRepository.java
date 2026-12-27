package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.domain.TermType;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.academicstructure.entity.Term;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TermRepository extends JpaRepository<Term, Long> {

    long countByStatus(com.red_escuela.backend.shared.domain.StatusType status);

    List<Term> findByStatus(StatusType status);

    List<Term> findByStatusAndEndDateLessThan(StatusType status, java.time.LocalDateTime before);

    boolean existsByStatusAndEndDateGreaterThanEqualAndEndDateLessThan(StatusType status, java.time.LocalDateTime fromInclusive,
                                                                       java.time.LocalDateTime untilExclusive);

    boolean existsByYearAndTypeAndStatus(Integer year, TermType type, StatusType status);

    boolean existsByYearAndTypeAndStatusAndIdNot(Integer year, TermType type, StatusType status, Long id);

    @Query("""
            select distinct ss.term from SubjectSection ss, ProgramSubject ps
            where ps.subject = ss.subject and ps.program.id = :programId and ss.term is not null
            """)
    List<Term> findTermsOfProgram(@Param("programId") Long programId);

    java.util.Optional<Term> findFirstByStatusAndStartDateGreaterThanOrderByStartDateAsc(StatusType status, java.time.LocalDateTime moment);

    java.util.Optional<Term> findFirstByYearAndTypeOrderByIdAsc(Integer year, com.red_escuela.backend.academicstructure.domain.TermType type);
}
