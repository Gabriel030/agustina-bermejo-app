package com.red_escuela.backend.attendance.repository;

import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.entity.ClassSessionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ClassSessionRepository extends JpaRepository<ClassSession, Long> {

    Optional<ClassSession> findBySubjectSectionIdAndClassDate(Long subjectSectionId, LocalDate classDate);

    Optional<ClassSession> findByCourseSubjectSectionIdAndClassDate(Long courseSubjectSectionId, LocalDate classDate);

    List<ClassSession> findBySubjectSectionIdInAndStatusAndClassDateBetween(
            Collection<Long> sectionIds, ClassSessionStatus status,
            LocalDate from, LocalDate to);

    List<ClassSession> findByCourseSubjectSectionIdInAndStatusAndClassDateBetween(
            Collection<Long> sectionIds, ClassSessionStatus status,
            LocalDate from, LocalDate to);

    List<ClassSession> findByClassDate(LocalDate classDate);

    List<ClassSession> findBySubjectSectionId(Long subjectSectionId);

    List<ClassSession> findBySubjectSectionIdIn(java.util.Collection<Long> subjectSectionIds);

    List<ClassSession> findByCourseSubjectSectionId(Long courseSubjectSectionId);

    @EntityGraph(attributePaths = {"createdBy", "createdBy.person", "createdByPerson"})
    Page<ClassSession> findBySubjectSectionIdOrderByClassDateAsc(Long subjectSectionId, Pageable pageable);

    @EntityGraph(attributePaths = {"createdBy", "createdBy.person", "createdByPerson"})
    Page<ClassSession> findByCourseSubjectSectionIdOrderByClassDateAsc(Long courseSubjectSectionId, Pageable pageable);

    @EntityGraph(attributePaths = {"createdBy", "createdBy.person", "createdByPerson"})
    List<ClassSession> findAllBySubjectSectionIdOrderByClassDateAsc(Long subjectSectionId);

    @EntityGraph(attributePaths = {"createdBy", "createdBy.person", "createdByPerson"})
    List<ClassSession> findAllByCourseSubjectSectionIdOrderByClassDateAsc(Long courseSubjectSectionId);

    @Modifying
    @Query("""
            delete from ClassSession cs
            where cs.subjectSection.id = :sectionId and cs.classDate = :classDate
              and cs.status = com.red_escuela.backend.attendance.entity.ClassSessionStatus.HELD
              and not exists (select 1 from Attendance a
                              where a.programSubjectSectionEnrollment.subjectSection.id = :sectionId and a.classDate = :classDate)
            """)
    int deleteHeldWithoutAttendance(@Param("sectionId") Long sectionId, @Param("classDate") LocalDate classDate);
}
