package com.red_escuela.backend.evaluation.repository;

import org.springframework.data.jpa.repository.Modifying;
import java.util.Collection;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface GradeItemRepository extends JpaRepository<GradeItem, Long> {

    @Query("select count(g) > 0 from GradeItem g where g.programSubjectSectionEnrollment.subjectSection.id = :sectionId "
            + "and g.score is not null")
    boolean existsGradedByProgramSection(@Param("sectionId") Long sectionId);

    @Query("select count(g) > 0 from GradeItem g where g.courseSubjectSectionEnrollment.courseSubjectSection.id = :sectionId "
            + "and g.score is not null")
    boolean existsGradedByCourseSection(@Param("sectionId") Long sectionId);

    @Query("select max(g.sequenceNumber) from GradeItem g where g.programSubjectSectionEnrollment.subjectSection.id in :sectionIds "
            + "and g.type = :type and g.score is not null")
    Integer findHighestGradedSequenceNumberByProgramSections(@Param("sectionIds") Collection<Long> sectionIds,
                                                             @Param("type") GradeItemType type);

    @Query("select count(g) > 0 from GradeItem g where g.programSubjectSectionEnrollment.subjectSection.id in :sectionIds "
            + "and g.type = :type and g.score is not null")
    boolean existsGradedOfTypeByProgramSections(@Param("sectionIds") Collection<Long> sectionIds,
                                                @Param("type") GradeItemType type);

    List<GradeItem> findByProgramSubjectSectionEnrollmentId(Long enrollmentId);

    boolean existsByProgramSubjectSectionEnrollmentId(Long enrollmentId);

    List<GradeItem> findByProgramSubjectSectionEnrollmentIdIn(List<Long> enrollmentIds);

    List<GradeItem> findByCourseSubjectSectionEnrollmentIdIn(List<Long> enrollmentIds);

    List<GradeItem> findByCourseSubjectSectionEnrollmentId(Long enrollmentId);

    List<GradeItem> findByExamBoardId(Long examBoardId);

    List<GradeItem> findByExamBoardIdAndProgramSubjectSectionEnrollmentId(Long examBoardId, Long enrollmentId);

    List<GradeItem> findByExamBoardIdAndCourseSubjectSectionEnrollmentId(Long examBoardId, Long enrollmentId);

    Optional<GradeItem> findByProgramSubjectSectionEnrollmentIdAndTypeAndSequenceNumber(
            Long enrollmentId, GradeItemType type, Integer sequenceNumber);

    Optional<GradeItem> findByCourseSubjectSectionEnrollmentIdAndTypeAndSequenceNumber(
            Long enrollmentId, GradeItemType type, Integer sequenceNumber);

    @Query("select count(g) from GradeItem g where g.programSubjectSectionEnrollment.subjectSection.id = :sectionId "
            + "and g.type = :type and g.sequenceNumber = :sequenceNumber")
    long countByProgramSection(@Param("sectionId") Long sectionId, @Param("type") GradeItemType type,
                               @Param("sequenceNumber") Integer sequenceNumber);

    @Query("select count(distinct g.programSubjectSectionEnrollment.id) from GradeItem g "
            + "where g.programSubjectSectionEnrollment.subjectSection.id = :sectionId "
            + "and g.type = :type and g.sequenceNumber = :sequenceNumber")
    long countEnrollmentsByProgramSection(@Param("sectionId") Long sectionId, @Param("type") GradeItemType type,
                                          @Param("sequenceNumber") Integer sequenceNumber);

    @Query("select count(g) from GradeItem g where g.courseSubjectSectionEnrollment.courseSubjectSection.id = :sectionId "
            + "and g.type = :type and g.sequenceNumber = :sequenceNumber")
    long countByCourseSection(@Param("sectionId") Long sectionId, @Param("type") GradeItemType type,
                              @Param("sequenceNumber") Integer sequenceNumber);

    @Query("select distinct g.programSubjectSectionEnrollment.student.person.id from GradeItem g "
            + "where g.programSubjectSectionEnrollment.subjectSection.id = :sectionId "
            + "and g.type = :type and g.sequenceNumber = :sequenceNumber")
    List<Long> findStudentPersonIdsByProgramSection(@Param("sectionId") Long sectionId, @Param("type") GradeItemType type,
                                                    @Param("sequenceNumber") Integer sequenceNumber);

    @Query("select distinct g.courseSubjectSectionEnrollment.student.person.id from GradeItem g "
            + "where g.courseSubjectSectionEnrollment.courseSubjectSection.id = :sectionId "
            + "and g.type = :type and g.sequenceNumber = :sequenceNumber")
    List<Long> findStudentPersonIdsByCourseSection(@Param("sectionId") Long sectionId, @Param("type") GradeItemType type,
                                                   @Param("sequenceNumber") Integer sequenceNumber);

    @Query("select distinct g.programSubjectSectionEnrollment.id from GradeItem g "
            + "where g.programSubjectSectionEnrollment.subjectSection.id = :sectionId "
            + "and g.type = :type and g.sequenceNumber = :sequenceNumber")
    List<Long> findEnrollmentIdsByProgramSection(@Param("sectionId") Long sectionId, @Param("type") GradeItemType type,
                                                 @Param("sequenceNumber") Integer sequenceNumber);

    @Query("select distinct g.courseSubjectSectionEnrollment.id from GradeItem g "
            + "where g.courseSubjectSectionEnrollment.courseSubjectSection.id = :sectionId "
            + "and g.type = :type and g.sequenceNumber = :sequenceNumber")
    List<Long> findEnrollmentIdsByCourseSection(@Param("sectionId") Long sectionId, @Param("type") GradeItemType type,
                                                @Param("sequenceNumber") Integer sequenceNumber);

    @Query("select count(distinct g.courseSubjectSectionEnrollment.id) from GradeItem g "
            + "where g.courseSubjectSectionEnrollment.courseSubjectSection.id = :sectionId "
            + "and g.type = :type and g.sequenceNumber = :sequenceNumber")
    long countEnrollmentsByCourseSection(@Param("sectionId") Long sectionId, @Param("type") GradeItemType type,
                                         @Param("sequenceNumber") Integer sequenceNumber);

    @Query("""
            select distinct new com.red_escuela.backend.evaluation.repository.GradeItemSlot(
                   g.programSubjectSectionEnrollment.subjectSection.id, g.type, g.sequenceNumber)
            from GradeItem g where g.id in :ids
            """)
    List<GradeItemSlot> slotsOf(@Param("ids") Collection<Long> ids);

    @Modifying
    @Query("delete from GradeItem g where g.id in :ids")
    int deleteByIdIn(@Param("ids") Collection<Long> ids);
}
