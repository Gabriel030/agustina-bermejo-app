package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.domain.CourseNotFoundException;
import com.red_escuela.backend.academicstructure.exception.CycleNotFoundException;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Component
@Transactional(readOnly = true)
public class CourseCatalogFinder {

    private final CourseRepository courseRepository;
    private final CourseSubjectRepository courseSubjectRepository;
    private final CourseSubjectSectionRepository courseSectionRepository;

    private final AcademicOfferingCycleRepository cycleRepository;

    public CourseCatalogFinder(CourseRepository courseRepository,
                               CourseSubjectRepository courseSubjectRepository,
                               CourseSubjectSectionRepository courseSectionRepository,
                               AcademicOfferingCycleRepository cycleRepository) {
        this.courseRepository = courseRepository;
        this.courseSubjectRepository = courseSubjectRepository;
        this.courseSectionRepository = courseSectionRepository;
        this.cycleRepository = cycleRepository;
    }

    public Course findCourseEntity(Long courseId) {
        return courseRepository.findById(courseId).orElseThrow(() -> new CourseNotFoundException(courseId));
    }

    public List<CourseEditionView> findApprovedEditions(Long courseId, LocalDateTime moment) {
        findCourseEntity(courseId);
        return cycleRepository.findByCourseIdAndStatusOrderById(courseId, AcademicOfferingCycleStatus.APPROVED).stream()
                .map(cycle -> new CourseEditionView(cycle.getId(), courseId, cycle.getCapacity(),
                        cycle.isRegistrationOpenAt(moment)))
                .toList();
    }

    public List<CourseEditionPricingView> findEditionsForPricing(Long courseId) {
        String courseName = findCourseEntity(courseId).getName();
        return Arrays.stream(AcademicOfferingCycleStatus.values())
                .filter(status -> status != AcademicOfferingCycleStatus.REJECTED)
                .flatMap(status -> cycleRepository.findByCourseIdAndStatusOrderById(courseId, status).stream())
                .map(cycle -> new CourseEditionPricingView(cycle.getId(), courseName,
                        cycle.getCoursePeriod() == null ? null : cycle.getCoursePeriod().getStartDate()))
                .sorted(Comparator.comparing(CourseEditionPricingView::editionId))
                .toList();
    }

    public Optional<CourseEditionDatesView> findEditionDates(Long editionId) {
        return Optional.ofNullable(editionId)
                .flatMap(cycleRepository::findById)
                .map(AcademicOfferingCycle::getCoursePeriod)
                .map(period -> new CourseEditionDatesView(period.getStartDate(), period.getEndDate()));
    }

    public Optional<CourseEditionStartView> findEarliestOpenEdition(Long courseId, LocalDateTime moment) {
        return findApprovedEditions(courseId, moment).stream()
                .filter(CourseEditionView::open)
                .flatMap(edition -> findEditionDates(edition.id()).map(CourseEditionDatesView::startDate).stream()
                        .map(startDate -> new CourseEditionStartView(edition.id(), startDate)))
                .min(Comparator.comparing(CourseEditionStartView::startDate));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lockEdition(Long editionId) {
        cycleRepository.findByIdForUpdate(editionId)
                .orElseThrow(() -> new CycleNotFoundException(editionId));
    }

    public List<CourseModuleView> findActiveModules(Long courseId) {
        return courseSubjectRepository.findByCourseIdAndStatusOrderBySortOrder(courseId, StatusType.ACTIVE).stream()
                .map(this::toModuleView)
                .toList();
    }

    public List<CourseSectionView> findSectionsOpenForEnrollmentOfModule(Long courseSubjectId) {
        return courseSectionRepository.findByCourseSubjectIdAndStatus(courseSubjectId, StatusType.ACTIVE).stream()
                .filter(CourseSubjectSection::isOpenForEnrollment)
                .map(this::toSectionView)
                .toList();
    }

    public Optional<CourseEditionDatesView> findEffectiveEditionDates(Long editionId) {
        return Optional.ofNullable(editionId)
                .flatMap(cycleRepository::findById)
                .map(cycle -> new CourseEditionDatesView(cycle.effectiveStartDate(), cycle.effectiveEndDate()));
    }

    public Optional<LocalDate> findEditionWaitlistDeadline(Long editionId) {
        return cycleRepository.findById(editionId)
                .flatMap(cycle -> cycle.getCourse().waitlistDeadlineFor(cycle.effectiveStartDate()));
    }

    public boolean hasEditionWaitlistDeadlinePassed(Long editionId, LocalDate today) {
        return cycleRepository.findById(editionId)
                .map(cycle -> cycle.getCourse().waitlistDeadlineHasPassed(cycle.effectiveStartDate(), cycle.effectiveEndDate(), today))
                .orElse(false);
    }

    private CourseModuleView toModuleView(CourseSubject courseSubject) {
        return new CourseModuleView(courseSubject.getId(), courseSubject.getName());
    }

    private CourseSectionView toSectionView(CourseSubjectSection section) {
        return new CourseSectionView(section.getId(), section.getCourseSubject().getId(),
                section.getCourseSubject().getCourse().getId(), section.getTerm().getId(), section.getCapacity(),
                section.getName(),
                section.getAcademicOfferingCycle() == null ? null : section.getAcademicOfferingCycle().getId());
    }
}
