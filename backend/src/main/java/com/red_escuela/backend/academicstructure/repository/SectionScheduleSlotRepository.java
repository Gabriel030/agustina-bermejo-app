package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

public interface SectionScheduleSlotRepository extends JpaRepository<SectionScheduleSlot, Long> {

    @Query("""
            select s from SectionScheduleSlot s
            left join s.subjectSection ss
            left join ss.term sst
            left join ss.academicOfferingCycle ssc
            left join s.courseSection cs
            left join cs.term cst
            left join cs.academicOfferingCycle csc
            where s.dayOfWeek = :dayOfWeek
            and s.startTime < :endTime
            and s.endTime > :startTime
            and (
                sst.id = :sharedTermId
                or (cst.id = :sharedTermId
                    and csc.coursePeriod.startDate is null and csc.coursePeriod.endDate is null)
                or (sst.startDate <= :periodEnd and sst.endDate >= :periodStart)
                or ((csc.coursePeriod.startDate <= :lastDay
                        or (csc.coursePeriod.startDate is null and cst.startDate <= :periodEnd))
                    and (csc.coursePeriod.endDate >= :firstDay
                        or (csc.coursePeriod.endDate is null and cst.endDate >= :periodStart)))
            )
            and (
                ss.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
                or cs.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
                or ssc.status in (
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.DRAFT,
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.PENDING_APPROVAL)
                or csc.status in (
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.DRAFT,
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.PENDING_APPROVAL)
            )
            """)
    List<SectionScheduleSlot> findOccupyingSlots(
            @Param("sharedTermId") Long sharedTermId,
            @Param("periodStart") LocalDateTime periodStart,
            @Param("periodEnd") LocalDateTime periodEnd,
            @Param("firstDay") LocalDate firstDay,
            @Param("lastDay") LocalDate lastDay,
            @Param("dayOfWeek") DayOfWeek dayOfWeek,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime
    );

    @Query("""
            select s from SectionScheduleSlot s
            left join s.subjectSection ss
            left join ss.term sst
            left join ss.academicOfferingCycle ssc
            left join s.courseSection cs
            left join cs.term cst
            left join cs.academicOfferingCycle csc
            where s.dayOfWeek = :dayOfWeek
            and s.startTime < :endTime
            and s.endTime > :startTime
            and (
                (ss is not null and exists (
                    select 1 from SubjectSectionInstructor i
                    where i.section = ss and i.instructor.id = :instructorId))
                or (cs is not null and exists (
                    select 1 from CourseSubjectSectionInstructor ci
                    where ci.section = cs and ci.instructor.id = :instructorId))
            )
            and (
                sst.id = :sharedTermId
                or (cst.id = :sharedTermId
                    and csc.coursePeriod.startDate is null and csc.coursePeriod.endDate is null)
                or (sst.startDate <= :periodEnd and sst.endDate >= :periodStart)
                or ((csc.coursePeriod.startDate <= :lastDay
                        or (csc.coursePeriod.startDate is null and cst.startDate <= :periodEnd))
                    and (csc.coursePeriod.endDate >= :firstDay
                        or (csc.coursePeriod.endDate is null and cst.endDate >= :periodStart)))
            )
            and (
                ss.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
                or cs.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
                or ssc.status in (
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.DRAFT,
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.PENDING_APPROVAL)
                or csc.status in (
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.DRAFT,
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.PENDING_APPROVAL)
            )
            """)
    List<SectionScheduleSlot> findInstructorOccupyingSlots(
            @Param("instructorId") Long instructorId,
            @Param("sharedTermId") Long sharedTermId,
            @Param("periodStart") LocalDateTime periodStart,
            @Param("periodEnd") LocalDateTime periodEnd,
            @Param("firstDay") LocalDate firstDay,
            @Param("lastDay") LocalDate lastDay,
            @Param("dayOfWeek") DayOfWeek dayOfWeek,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime
    );

    @Query("""
            select s from SectionScheduleSlot s
            join fetch s.classroom
            left join fetch s.subjectSection ss
            left join fetch ss.term sst
            left join fetch ss.subject
            left join ss.academicOfferingCycle ssc
            left join fetch s.courseSection cs
            left join fetch cs.term cst
            left join fetch cs.courseSubject ccs
            left join fetch ccs.course
            left join cs.academicOfferingCycle csc
            where s.dayOfWeek = :dayOfWeek
            and s.startTime < :endTime
            and s.endTime > :startTime
            and (
                (sst.startDate <= :windowEnd and sst.endDate >= :windowStart)
                or ((csc.coursePeriod.startDate <= :lastDay
                        or (csc.coursePeriod.startDate is null and cst.startDate <= :windowEnd))
                    and (csc.coursePeriod.endDate >= :firstDay
                        or (csc.coursePeriod.endDate is null and cst.endDate >= :windowStart)))
            )
            and (
                ss.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
                or cs.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
                or ssc.status in (
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.DRAFT,
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.PENDING_APPROVAL)
                or csc.status in (
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.DRAFT,
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.PENDING_APPROVAL)
            )
            """)
    List<SectionScheduleSlot> findOccupantSlotsInWindow(
            @Param("windowStart") LocalDateTime windowStart,
            @Param("windowEnd") LocalDateTime windowEnd,
            @Param("firstDay") LocalDate firstDay,
            @Param("lastDay") LocalDate lastDay,
            @Param("dayOfWeek") DayOfWeek dayOfWeek,
            @Param("startTime") LocalTime startTime,
            @Param("endTime") LocalTime endTime
    );

    @Query("""
            select s from SectionScheduleSlot s
            join fetch s.classroom
            left join fetch s.subjectSection ss
            left join fetch ss.term sst
            left join fetch ss.subject
            left join ss.academicOfferingCycle ssc
            left join fetch s.courseSection cs
            left join fetch cs.term cst
            left join fetch cs.courseSubject ccs
            left join fetch ccs.course
            left join cs.academicOfferingCycle csc
            where s.classroom.id = :classroomId
            and (
                (sst.startDate <= :windowEnd and sst.endDate >= :windowStart)
                or ((csc.coursePeriod.startDate <= :lastDay
                        or (csc.coursePeriod.startDate is null and cst.startDate <= :windowEnd))
                    and (csc.coursePeriod.endDate >= :firstDay
                        or (csc.coursePeriod.endDate is null and cst.endDate >= :windowStart)))
            )
            and (
                ss.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
                or cs.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
                or ssc.status in (
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.DRAFT,
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.PENDING_APPROVAL)
                or csc.status in (
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.DRAFT,
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.PENDING_APPROVAL)
            )
            """)
    List<SectionScheduleSlot> findClassroomSlotsInWindow(
            @Param("classroomId") Long classroomId,
            @Param("windowStart") LocalDateTime windowStart,
            @Param("windowEnd") LocalDateTime windowEnd,
            @Param("firstDay") LocalDate firstDay,
            @Param("lastDay") LocalDate lastDay
    );

    @Query("""
            select s from SectionScheduleSlot s
            left join s.subjectSection ss
            left join ss.academicOfferingCycle ssc
            left join s.courseSection cs
            left join cs.academicOfferingCycle csc
            where s.classroom.id = :classroomId
            and (
                ss.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
                or cs.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
                or ssc.status in (
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.DRAFT,
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.PENDING_APPROVAL)
                or csc.status in (
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.DRAFT,
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.PENDING_APPROVAL)
            )
            """)
    List<SectionScheduleSlot> findSlotsOfActiveSectionsInClassroom(@Param("classroomId") Long classroomId);

    @Query("""
            select s from SectionScheduleSlot s
            left join fetch s.subjectSection ss
            left join ss.academicOfferingCycle ssc
            left join fetch s.courseSection cs
            left join cs.academicOfferingCycle csc
            where s.classroom.id in :classroomIds
            and (
                ss.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
                or cs.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
                or ssc.status in (
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.DRAFT,
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.PENDING_APPROVAL)
                or csc.status in (
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.DRAFT,
                    com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.PENDING_APPROVAL)
            )
            """)
    List<SectionScheduleSlot> findSlotsOfActiveSectionsInClassrooms(@Param("classroomIds") Collection<Long> classroomIds);

    @Query("""
            select s from SectionScheduleSlot s
            left join fetch s.subjectSection ss
            left join fetch s.courseSection cs
            where ss.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
            or cs.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE
            """)
    List<SectionScheduleSlot> findSlotsOfActiveSections();

    List<SectionScheduleSlot> findBySubjectSectionId(Long subjectSectionId);

    List<SectionScheduleSlot> findByCourseSectionId(Long courseSectionId);

    List<SectionScheduleSlot> findBySubjectSectionIdInOrderByIdAsc(Collection<Long> subjectSectionIds);

    List<SectionScheduleSlot> findByCourseSectionIdInOrderByIdAsc(Collection<Long> courseSectionIds);

    @Query("""
            select s from SectionScheduleSlot s
            join fetch s.classroom
            where s.subjectSection.id in :sectionIds
            """)
    List<SectionScheduleSlot> findWithClassroomBySubjectSectionIdIn(@Param("sectionIds") java.util.Collection<Long> sectionIds);

    @Query("""
            select s from SectionScheduleSlot s
            join fetch s.classroom
            where s.courseSection.id in :sectionIds
            """)
    List<SectionScheduleSlot> findWithClassroomByCourseSectionIdIn(@Param("sectionIds") java.util.Collection<Long> sectionIds);
}
