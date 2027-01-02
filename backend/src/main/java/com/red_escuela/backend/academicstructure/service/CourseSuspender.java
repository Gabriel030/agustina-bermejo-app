package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CourseEditionSuspensionImpact;
import com.red_escuela.backend.academicstructure.api.CourseEditionSuspensionPort;
import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.CourseSuspensionPreviewResponse;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.exception.CourseSuspensionBlockedException;
import com.red_escuela.backend.academicstructure.exception.CourseSuspensionNotAvailableException;
import com.red_escuela.backend.academicstructure.exception.CourseSuspensionRequiresDirectionException;
import com.red_escuela.backend.academicstructure.exception.CycleNotFoundException;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Service
public class CourseSuspender {

    private static final String SUSPEND_COURSES = "billing.apply_pricing_and_configuration_without_approval";

    private final AcademicOfferingCycleRepository cycleRepository;
    private final CourseSubjectSectionRepository courseSectionRepository;
    private final CourseEditionSuspensionPort suspensionPort;
    private final PermissionGate permissionGate;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CourseSuspender(AcademicOfferingCycleRepository cycleRepository, CourseSubjectSectionRepository courseSectionRepository,
                           CourseEditionSuspensionPort suspensionPort, PermissionGate permissionGate, AuditTrail auditTrail, Clock clock) {
        this.cycleRepository = cycleRepository;
        this.courseSectionRepository = courseSectionRepository;
        this.suspensionPort = suspensionPort;
        this.permissionGate = permissionGate;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public CourseSuspensionPreviewResponse preview(Long cycleId) {
        requireDirection();
        AcademicOfferingCycle cycle = cycleRepository.findById(cycleId).orElseThrow(() -> new CycleNotFoundException(cycleId));
        requireSuspendable(cycle);
        return CourseSuspensionPreviewResponse.from(suspensionPort.previewSuspension(cycleId, cycle.lastDictatedMonthOn(LocalDate.now(clock))));
    }

    @Transactional
    public AcademicOfferingCycleResponse suspend(Long cycleId, String reason) {
        requireDirection();
        AcademicOfferingCycle cycle = cycleRepository.findByIdForUpdate(cycleId).orElseThrow(() -> new CycleNotFoundException(cycleId));
        if (!cycle.isSuspended()) {
            suspendApproved(cycle, reason);
        }
        return AcademicOfferingCycleResponse.from(cycle, courseSectionRepository.findByAcademicOfferingCycleId(cycleId).size());
    }

    private void suspendApproved(AcademicOfferingCycle cycle, String reason) {
        requireSuspendable(cycle);
        var lastDictatedMonth = cycle.lastDictatedMonthOn(LocalDate.now(clock));
        CourseEditionSuspensionImpact impact = suspensionPort.previewSuspension(cycle.getId(), lastDictatedMonth);
        if (impact.blockedInvoices() > 0) {
            throw new CourseSuspensionBlockedException(impact.blockedInvoices());
        }
        cycle.suspend();
        suspensionPort.withdrawEveryStudent(cycle.getId(), lastDictatedMonth, reason);
        auditTrail.record(new AuditRecord(AuditAction.COURSE_SUSPENDED, AuditEntityType.ACADEMIC_OFFERING_CYCLE, cycle.getId(),
                "{\"status\":\"APPROVED\"}", "{\"status\":\"SUSPENDED\"}", reason));
    }

    private void requireSuspendable(AcademicOfferingCycle cycle) {
        if (cycle.getCourse() == null || cycle.getStatus() != AcademicOfferingCycleStatus.APPROVED) {
            throw new CourseSuspensionNotAvailableException();
        }
    }

    private void requireDirection() {
        if (!permissionGate.allows(SecurityContextHolder.getContext().getAuthentication(), SUSPEND_COURSES)) {
            throw new CourseSuspensionRequiresDirectionException();
        }
    }
}
