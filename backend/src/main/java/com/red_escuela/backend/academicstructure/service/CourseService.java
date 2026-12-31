package com.red_escuela.backend.academicstructure.service;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;

import com.red_escuela.backend.academicstructure.dto.CreateCourseRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateCourseRequest;
import com.red_escuela.backend.academicstructure.domain.CatalogArea;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.TeachingMode;
import com.red_escuela.backend.identity.api.CohortResponsibleAssigner;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.domain.CourseNotFoundException;
import com.red_escuela.backend.academicstructure.exception.OfferingListPriceNotPositiveException;
import com.red_escuela.backend.academicstructure.api.TermNotFoundException;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.TermRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.CurrencyMismatchException;
import com.red_escuela.backend.shared.domain.Money;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import com.red_escuela.backend.academicstructure.api.PricedOfferingFinder;
import com.red_escuela.backend.shared.pricing.OfferingFee;
import com.red_escuela.backend.shared.pricing.OfferingPriceCatalog;
import com.red_escuela.backend.shared.pricing.OfferingReference;

@Service
public class CourseService {

    private final CourseRepository courseRepository;
    private final TermRepository termRepository;
    private final OfferingPriceCatalog offeringPriceCatalog;
    private final OfferingListPriceReader listPriceReader;
    private final CurrentPersonService currentPersonService;
    private final CapacityChangeEvents capacityChangeEvents;
    private final CohortResponsibleAssigner responsibleAssigner;
    private final PricedOfferingFinder pricedOfferingFinder;
    private final AcademicOfferingCycleRepository cycleRepository;

    public CourseService(CourseRepository courseRepository, TermRepository termRepository,
                          OfferingPriceCatalog offeringPriceCatalog, OfferingListPriceReader listPriceReader, CurrentPersonService currentPersonService,
                          CapacityChangeEvents capacityChangeEvents, CohortResponsibleAssigner responsibleAssigner,
                          PricedOfferingFinder pricedOfferingFinder,
                          AcademicOfferingCycleRepository cycleRepository) {
        this.pricedOfferingFinder = pricedOfferingFinder;
        this.cycleRepository = cycleRepository;
        this.capacityChangeEvents = capacityChangeEvents;
        this.responsibleAssigner = responsibleAssigner;
        this.courseRepository = courseRepository;
        this.termRepository = termRepository;
        this.offeringPriceCatalog = offeringPriceCatalog;
        this.listPriceReader = listPriceReader;
        this.currentPersonService = currentPersonService;
    }

    @Transactional
    public Course create(CreateCourseRequest request) {
        requirePositive(request.price());
        Term term = termRepository.findById(request.termId())
                .orElseThrow(() -> new TermNotFoundException(request.termId()));

        Currency currency = resolveCurrency(request.price(), request.currency());
        Course course = Course.builder()
                .name(request.name())
                .term(term)
                .schedule(request.schedule())
                .capacity(request.capacity())
                .durationMonths(request.durationMonths())
                .durationHours(request.durationHours())
                .teachingMode(request.teachingMode())
                .registrationStart(request.registrationStart())
                .registrationEnd(request.registrationEnd())
                .isActive(StatusType.ACTIVE)
                .currency(currency)
                .catalogArea(request.area())
                .awardedTitle(textOrNull(request.awardedTitle()))
                .audienceAndOutcomes(textOrNull(request.audienceAndOutcomes()))
                .admissionRequirements(textOrNull(request.admissionRequirements()))
                .build();
        course.requireValidRegistrationWindow();
        Course saved = courseRepository.save(course);

        Person actor = currentPersonService.resolveCurrentPerson();
        responsibleAssigner.assignToCourse(saved.getId(), request.responsiblePreceptorIds(), actor.getId());
        offeringPriceCatalog.registerInitialOfferingPrice(OfferingReference.ofCourse(saved.getId()), OfferingFee.MONTHLY_INSTALLMENT, request.price(), request.priceEffectiveFrom(), actor.getId());
        return withListPrice(saved);
    }

    @Transactional
    public Course update(Long id, UpdateCourseRequest request) {
        Course course = findOrThrow(id);
        Integer previousCapacity = course.getCapacity();
        TeachingMode previousTeachingMode = course.getTeachingMode();
        LocalDateTime previousRegistrationStart = course.getRegistrationStart();
        LocalDateTime previousRegistrationEnd = course.getRegistrationEnd();
        if (request.price() != null) {
            requirePositive(request.price());
        }
        Optional.ofNullable(request.name()).ifPresent(course::setName);
        Optional.ofNullable(request.schedule()).ifPresent(course::setSchedule);
        Optional.ofNullable(request.capacity()).ifPresent(course::setCapacity);
        adjustPriceIfChanged(course, request.price(), request.priceEffectiveFrom());
        Optional.ofNullable(request.durationMonths()).ifPresent(course::setDurationMonths);
        Optional.ofNullable(request.durationHours()).ifPresent(course::setDurationHours);
        Optional.ofNullable(request.teachingMode()).ifPresent(course::setTeachingMode);
        Optional.ofNullable(request.registrationStart()).ifPresent(course::setRegistrationStart);
        Optional.ofNullable(request.registrationEnd()).ifPresent(course::setRegistrationEnd);
        Optional.ofNullable(request.area()).ifPresent(course::assignCatalogArea);
        Optional.ofNullable(request.awardedTitle()).ifPresent(text -> course.setAwardedTitle(textOrNull(text)));
        Optional.ofNullable(request.audienceAndOutcomes()).ifPresent(text -> course.setAudienceAndOutcomes(textOrNull(text)));
        Optional.ofNullable(request.admissionRequirements()).ifPresent(text -> course.setAdmissionRequirements(textOrNull(text)));
        course.requireValidRegistrationWindow();
        Course saved = courseRepository.save(course);
        if (request.teachingMode() != null || request.capacity() != null) {
            refreshOpenEditions(id, previousTeachingMode, previousCapacity);
        }
        if (request.registrationStart() != null || request.registrationEnd() != null) {
            propagateRegistrationWindow(id, previousRegistrationStart, previousRegistrationEnd);
        }
        capacityChangeEvents.courseChanged(saved.getId(), previousCapacity, saved.getCapacity());
        return withListPrice(saved);
    }

    private void refreshOpenEditions(Long courseId, TeachingMode previousMode, Integer previousCapacity) {
        findUnclosedEditions(courseId)
                .forEach(cycle -> cycle.adoptCourseSettings(previousMode, previousCapacity));
    }

    private void propagateRegistrationWindow(Long courseId, LocalDateTime previousStart, LocalDateTime previousEnd) {
        findUnclosedEditions(courseId)
                .forEach(cycle -> cycle.adoptCourseRegistrationWindow(previousStart, previousEnd));
    }

    private List<AcademicOfferingCycle> findUnclosedEditions(Long courseId) {
        return cycleRepository.findByCourseIdOrderByCreatedAtDesc(courseId).stream()
                .filter(cycle -> cycle.getStatus() != AcademicOfferingCycleStatus.CLOSED)
                .toList();
    }

    private void adjustPriceIfChanged(Course course, Money requested, LocalDate requestedStart) {
        if (requested == null) {
            return;
        }
        course.requireCourseCurrency(requested);
        if (listPriceReader.findCourseTuition(course.getId()).filter(price -> price.amount().compareTo(requested.amount()) == 0).isPresent()) {
            return;
        }
        Person actor = currentPersonService.resolveCurrentPerson();
        offeringPriceCatalog.adjustOfferingPrice(OfferingReference.ofCourse(course.getId()), OfferingFee.MONTHLY_INSTALLMENT, requested, requestedStart, actor.getId());
    }

    private static String textOrNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    public List<Course> list(StatusType status, Boolean visibleInCatalog) {
        return list(status, visibleInCatalog, null);
    }

    public List<Course> list(StatusType status, Boolean visibleInCatalog, CatalogArea area) {
        List<Course> matching = courseRepository.findAll(Sort.by("name", "id")).stream()
                .filter(course -> status == null || course.getIsActive() == status)
                .filter(course -> visibleInCatalog == null || course.isVisibleInCatalog() == visibleInCatalog)
                .filter(course -> area == null || course.getCatalogArea() == area)
                .toList();
        List<Course> courses = Boolean.TRUE.equals(visibleInCatalog) ? onlyPriced(matching) : matching;
        Map<Long, Money> tuitions = listPriceReader.findCourseTuitions(courses.stream().map(Course::getId).toList());
        courses.forEach(course -> course.showListPrice(tuitions.get(course.getId())));
        return courses;
    }

    private List<Course> onlyPriced(List<Course> courses) {
        Set<Long> priced = pricedOfferingFinder.findPricedCourseIds(courses.stream().map(Course::getId).toList());
        return courses.stream().filter(course -> priced.contains(course.getId())).toList();
    }

    public Course get(Long id) {
        return withListPrice(findOrThrow(id));
    }

    private Course withListPrice(Course course) {
        course.showListPrice(listPriceReader.findCourseTuition(course.getId()).orElse(null));
        return course;
    }

    private static void requirePositive(Money price) {
        if (price == null || price.amount().signum() <= 0) {
            throw new OfferingListPriceNotPositiveException("la cuota");
        }
    }

    @Transactional
    public void deactivate(Long id) {
        Course course = findOrThrow(id);
        course.setIsActive(StatusType.INACTIVE);
        courseRepository.save(course);
    }

    @Transactional
    public void reactivate(Long id) {
        Course course = findOrThrow(id);
        course.setIsActive(StatusType.ACTIVE);
        courseRepository.save(course);
    }

    private static Currency resolveCurrency(Money price, Currency requested) {
        if (price == null) {
            return Optional.ofNullable(requested).orElse(Currency.ARS);
        }
        if (requested != null && requested != price.currency()) {
            throw new CurrencyMismatchException(requested, price.currency());
        }
        return price.currency();
    }

    private Course findOrThrow(Long id) {
        return courseRepository.findById(id).orElseThrow(() -> new CourseNotFoundException(id));
    }
}
