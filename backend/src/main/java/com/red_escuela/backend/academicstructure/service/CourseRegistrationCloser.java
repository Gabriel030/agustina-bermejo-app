package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.exception.CourseEditionDatesNotAllowedException;
import com.red_escuela.backend.academicstructure.exception.CourseEditionDatesRequireDirectionException;
import com.red_escuela.backend.academicstructure.exception.CourseRegistrationAlreadyClosedException;
import com.red_escuela.backend.academicstructure.exception.CycleNotEditableException;
import com.red_escuela.backend.academicstructure.exception.CycleNotFoundException;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.stereotype.Service;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class CourseRegistrationCloser {

    private static final String CHANGE_APPROVED_DATES = "billing.apply_pricing_and_configuration_without_approval";

    private final AcademicOfferingCycleRepository cycleRepository;
    private final CourseSubjectSectionRepository courseSectionRepository;
    private final PermissionGate permissionGate;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CourseRegistrationCloser(AcademicOfferingCycleRepository cycleRepository,
                                          CourseSubjectSectionRepository courseSectionRepository,
                                          PermissionGate permissionGate,
                                          AuditTrail auditTrail,
                                          Clock clock) {
        this.cycleRepository = cycleRepository;
        this.courseSectionRepository = courseSectionRepository;
        this.permissionGate = permissionGate;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public AcademicOfferingCycleResponse close(Long cycleId, String reason) {
        AcademicOfferingCycle cycle = cycleRepository.findByIdForUpdate(cycleId)
                .orElseThrow(() -> new CycleNotFoundException(cycleId));
        if (cycle.getCourse() == null) {
            throw new CourseEditionDatesNotAllowedException();
        }
        if (cycle.getStatus() != AcademicOfferingCycleStatus.APPROVED) {
            throw new CycleNotEditableException(cycleId, cycle.getStatus());
        }
        if (!permissionGate.allows(SecurityContextHolder.getContext().getAuthentication(), CHANGE_APPROVED_DATES)) {
            throw new CourseEditionDatesRequireDirectionException();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (cycle.hasRegistrationClosedAt(now)) {
            throw new CourseRegistrationAlreadyClosedException();
        }
        String previous = snapshotOfClosing(cycle);
        cycle.closeRegistrationAt(now);
        auditTrail.record(new AuditRecord(AuditAction.COURSE_REGISTRATION_CLOSED, AuditEntityType.ACADEMIC_OFFERING_CYCLE,
                cycleId, previous, snapshotOfClosing(cycle), reason));
        return AcademicOfferingCycleResponse.from(cycle, courseSectionRepository.findByAcademicOfferingCycleId(cycleId).size());
    }

    private String snapshotOfClosing(AcademicOfferingCycle cycle) {
        var closesAt = cycle.getCoursePeriod() == null ? null : cycle.getCoursePeriod().getRegistrationEnd();
        return closesAt == null ? "{\"registrationEnd\":null}" : "{\"registrationEnd\":\"" + closesAt + "\"}";
    }
}
