package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.pricing.OfferingFee;
import com.red_escuela.backend.shared.pricing.OfferingPriceResolver;
import com.red_escuela.backend.academicstructure.domain.ProgramDuration;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class PublicOfferingFinder {

    private final ProgramRepository programRepository;
    private final CourseRepository courseRepository;
    private final ProgramCohortRepository programCohortRepository;
    private final OfferingPriceResolver offeringPriceResolver;
    private final PublicStudyPlanFinder publicStudyPlanFinder;
    private final Clock clock;
    private final PricedOfferingFinder pricedOfferingFinder;

    PublicOfferingFinder(ProgramRepository programRepository, CourseRepository courseRepository,
                         ProgramCohortRepository programCohortRepository,
                         OfferingPriceResolver offeringPriceResolver,
                         PublicStudyPlanFinder publicStudyPlanFinder, Clock clock,
                         PricedOfferingFinder pricedOfferingFinder) {
        this.pricedOfferingFinder = pricedOfferingFinder;
        this.programRepository = programRepository;
        this.courseRepository = courseRepository;
        this.programCohortRepository = programCohortRepository;
        this.offeringPriceResolver = offeringPriceResolver;
        this.publicStudyPlanFinder = publicStudyPlanFinder;
        this.clock = clock;
    }

    public List<PublicOffering> findPublishedPrograms() {
        List<Program> programs = programRepository.findByVisibleInCatalogTrueAndStatusOrderByNameAscIdAsc(StatusType.ACTIVE);
        Set<Long> priced = pricedOfferingFinder.findPricedProgramIds(programs.stream().map(Program::getId).toList());
        List<Long> programIds = programs.stream().map(Program::getId).filter(priced::contains).toList();
        Map<Long, Money> tuitions = listPrices(programIds, true, OfferingFee.MONTHLY_INSTALLMENT);
        Map<Long, Money> enrollmentFees = listPrices(programIds, true, OfferingFee.ENROLLMENT_FEE);
        LocalDate today = LocalDate.now(clock);
        return programs.stream()
                .filter(program -> priced.contains(program.getId()))
                .map(program -> offeringOf(program, tuitions.get(program.getId()), enrollmentFees.get(program.getId()), today))
                .toList();
    }

    public List<PublicOffering> findPublishedCourses() {
        List<Course> courses = courseRepository.findByVisibleInCatalogTrueAndIsActiveOrderByNameAscIdAsc(StatusType.ACTIVE);
        Set<Long> priced = pricedOfferingFinder.findPricedCourseIds(courses.stream().map(Course::getId).toList());
        Map<Long, Money> tuitions = listPrices(courses.stream().map(Course::getId).filter(priced::contains).toList(),
                false, OfferingFee.MONTHLY_INSTALLMENT);
        return courses.stream()
                .filter(course -> priced.contains(course.getId()))
                .map(course -> offeringOf(course, tuitions.get(course.getId())))
                .toList();
    }

    private Map<Long, Money> listPrices(List<Long> offeringIds, boolean programs, OfferingFee fee) {
        return offeringPriceResolver.findCurrentListPrices(offeringIds, programs, fee).entrySet().stream()
                .filter(price -> price.getValue().amount().signum() > 0)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    private PublicOffering offeringOf(Program program, Money tuition, Money enrollmentFee, LocalDate today) {
        Integer months = ProgramDuration.monthsFor(program.getTotalYears(), program.getTotalMonths());
        PublicCohortSchedule schedule = PublicCohortSchedule.of(
                programCohortRepository.findByProgramId(program.getId()), months, today);
        return new PublicOffering(program.getId(), program.getName(), nameOf(program.getCatalogArea()),
                nameOf(program.getTeachingMode()), program.getImagePath(), program.getAwardedTitle(),
                program.getAdmissionRequirements(), months, program.getTotalHoursRequired(), tuition, enrollmentFee,
                schedule.admissionOpen(), schedule.startDates(), publicStudyPlanFinder.findStudyPlan(program.getId()));
    }

    private static PublicOffering offeringOf(Course course, Money tuition) {
        return new PublicOffering(course.getId(), course.getName(), nameOf(course.getCatalogArea()),
                nameOf(course.getTeachingMode()), course.getImagePath(), course.getAwardedTitle(),
                course.getAdmissionRequirements(), course.getDurationMonths(), course.getDurationHours(), tuition,
                null, null, List.of(), List.of());
    }

    private static String nameOf(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
