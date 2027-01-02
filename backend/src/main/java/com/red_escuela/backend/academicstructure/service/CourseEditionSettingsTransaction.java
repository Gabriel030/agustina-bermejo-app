package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CourseEditionInstallmentsPort;
import com.red_escuela.backend.academicstructure.api.CourseOccupiedSeatsPort;
import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCourseEditionRequest;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.exception.CourseEditionAlreadyStartedException;
import com.red_escuela.backend.academicstructure.exception.CourseEditionCapacityBelowEnrolledException;
import com.red_escuela.backend.academicstructure.exception.CourseEditionDatesNotAllowedException;
import com.red_escuela.backend.academicstructure.exception.CourseEditionDatesRequireDirectionException;
import com.red_escuela.backend.academicstructure.exception.CourseEditionStartLockedByInstallmentsException;
import com.red_escuela.backend.academicstructure.exception.CycleNotEditableException;
import com.red_escuela.backend.academicstructure.exception.CycleNotFoundException;
import com.red_escuela.backend.academicstructure.exception.InvalidCourseEditionDatesException;
import com.red_escuela.backend.academicstructure.exception.InvalidRegistrationWindowException;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.SectionScheduleSlotRepository;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class CourseEditionSettingsTransaction {

    private static final String CHANGE_APPROVED_DATES = "billing.apply_pricing_and_configuration_without_approval";

    private final AcademicOfferingCycleRepository cycleRepository;
    private final CourseSubjectSectionRepository courseSectionRepository;
    private final SectionScheduleSlotRepository slotRepository;
    private final CourseOccupiedSeatsPort occupiedSeatsPort;
    private final CourseEditionInstallmentsPort installmentsPort;
    private final CapacityChangeEvents capacityChangeEvents;
    private final PermissionGate permissionGate;
    private final Clock clock;
    private final SectionReactivationAvailabilityChecker availabilityChecker;

    public CourseEditionSettingsTransaction(AcademicOfferingCycleRepository cycleRepository,
                                            CourseSubjectSectionRepository courseSectionRepository,
                                            SectionScheduleSlotRepository slotRepository,
                                            CourseOccupiedSeatsPort occupiedSeatsPort,
                                            CourseEditionInstallmentsPort installmentsPort,
                                            CapacityChangeEvents capacityChangeEvents,
                                            PermissionGate permissionGate,
                                            Clock clock,
                                            SectionReactivationAvailabilityChecker availabilityChecker) {
        this.cycleRepository = cycleRepository;
        this.courseSectionRepository = courseSectionRepository;
        this.slotRepository = slotRepository;
        this.occupiedSeatsPort = occupiedSeatsPort;
        this.installmentsPort = installmentsPort;
        this.capacityChangeEvents = capacityChangeEvents;
        this.permissionGate = permissionGate;
        this.clock = clock;
        this.availabilityChecker = availabilityChecker;
    }

    @Transactional
    public AcademicOfferingCycleResponse change(Long cycleId, UpdateCourseEditionRequest request) {
        AcademicOfferingCycle cycle = cycleRepository.findByIdForUpdate(cycleId)
                .orElseThrow(() -> new CycleNotFoundException(cycleId));
        if (cycle.getCourse() == null) {
            throw new CourseEditionDatesNotAllowedException();
        }
        if (cycle.getStatus() == AcademicOfferingCycleStatus.CLOSED || cycle.isSuspended()) {
            throw new CycleNotEditableException(cycleId, cycle.getStatus());
        }
        changePeriod(cycle, request);
        Integer previousCapacity = cycle.getCapacity();
        boolean capacityChanges = request.capacity() != null && !request.capacity().equals(previousCapacity);
        if (capacityChanges) {
            requireSeatsForEnrolled(cycleId, request.capacity());
        }
        cycle.overrideCourseSettings(request.teachingMode(), request.capacity());
        List<CourseSubjectSection> sections = courseSectionRepository.findByAcademicOfferingCycleId(cycleId);
        if (capacityChanges) {
            resizeSections(sections, previousCapacity, request.capacity());
            capacityChangeEvents.courseChanged(cycle.getCourse().getId(), previousCapacity, request.capacity());
        }
        return AcademicOfferingCycleResponse.from(cycle, sections.size());
    }

    private void changePeriod(AcademicOfferingCycle cycle, UpdateCourseEditionRequest request) {
        CourseEditionPeriod current = cycle.getCoursePeriod() == null
                ? new CourseEditionPeriod(null, null, null, null)
                : cycle.getCoursePeriod();
        LocalDate start = orCurrent(request.startDate(), current.getStartDate());
        LocalDate end = orCurrent(request.endDate(), current.getEndDate());
        LocalDateTime opens = orCurrent(request.registrationStart(), current.getRegistrationStart());
        LocalDateTime closes = orCurrent(request.registrationEnd(), current.getRegistrationEnd());
        boolean startChanges = !Objects.equals(start, current.getStartDate());
        boolean endChanges = !Objects.equals(end, current.getEndDate());
        boolean openingChanges = !Objects.equals(opens, current.getRegistrationStart());
        boolean closingChanges = !Objects.equals(closes, current.getRegistrationEnd());
        if (!startChanges && !endChanges && !openingChanges && !closingChanges) {
            return;
        }
        if (cycle.wasApproved()
                && !permissionGate.allows(SecurityContextHolder.getContext().getAuthentication(), CHANGE_APPROVED_DATES)) {
            throw new CourseEditionDatesRequireDirectionException();
        }
        if ((startChanges || openingChanges) && hasStarted(cycle, current)) {
            throw new CourseEditionAlreadyStartedException();
        }
        if (startChanges && installmentsPort.hasIssuedInstallments(cycle.getId())) {
            throw new CourseEditionStartLockedByInstallmentsException();
        }
        if ((startChanges || endChanges) && start != null && end != null && end.isBefore(start)) {
            throw new InvalidCourseEditionDatesException();
        }
        if ((openingChanges || closingChanges) && opens != null && closes != null && closes.isBefore(opens)) {
            throw new InvalidRegistrationWindowException(opens, closes);
        }
        var editionPeriod = new CourseEditionPeriod(start, end, opens, closes);
        if (startChanges || endChanges) {
            availabilityChecker.checkOccupyingCourseSectionsFitPeriod(cycle,
                    courseSectionRepository.findByAcademicOfferingCycleId(cycle.getId()),
                    SchedulePeriods.of(cycle.getTerm(), editionPeriod));
        }
        cycle.setCoursePeriod(editionPeriod);
    }

    private boolean hasStarted(AcademicOfferingCycle cycle, CourseEditionPeriod period) {
        return cycle.wasApproved() && period.getStartDate() != null
                && !period.getStartDate().isAfter(LocalDate.now(clock));
    }

    private void requireSeatsForEnrolled(Long cycleId, int capacity) {
        long occupied = occupiedSeatsPort.countOccupiedSeatsByEdition(List.of(cycleId)).getOrDefault(cycleId, 0L);
        if (capacity < occupied) {
            throw new CourseEditionCapacityBelowEnrolledException(occupied);
        }
    }

    private void resizeSections(List<CourseSubjectSection> sections, Integer previousCapacity, Integer capacity) {
        for (CourseSubjectSection section : sections) {
            if (!Objects.equals(section.getCapacity(), previousCapacity)) {
                continue;
            }
            slotRepository.findByCourseSectionId(section.getId())
                    .forEach(slot -> slot.getClassroom().ensureCanHost(capacity));
            section.setCapacity(capacity);
            capacityChangeEvents.courseSectionChanged(section.getId(), previousCapacity, capacity);
        }
    }

    private static <T> T orCurrent(T requested, T current) {
        return requested != null ? requested : current;
    }
}
