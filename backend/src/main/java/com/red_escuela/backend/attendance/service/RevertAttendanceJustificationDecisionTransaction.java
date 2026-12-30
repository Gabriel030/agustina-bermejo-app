package com.red_escuela.backend.attendance.service;

import com.red_escuela.backend.attendance.dto.AttendanceResponse;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.events.AttendanceJustificationReopenedEvent;
import com.red_escuela.backend.attendance.events.AttendanceStatusChangedEvent;
import com.red_escuela.backend.attendance.exception.AttendanceDecisionRevertWindowExpiredException;
import com.red_escuela.backend.attendance.exception.AttendanceJustificationNotDecidedException;
import com.red_escuela.backend.attendance.domain.AttendanceDecisionRevertWindow;
import com.red_escuela.backend.attendance.repository.AttendanceRepository;
import com.red_escuela.backend.attendance.specialist.AttendanceFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class RevertAttendanceJustificationDecisionTransaction {

    private final AttendanceRepository attendanceRepository;
    private final AttendanceFinder attendanceFinder;
    private final AuditTrail auditTrail;
    private final ApplicationEventPublisher eventPublisher;

    public RevertAttendanceJustificationDecisionTransaction(AttendanceRepository attendanceRepository,
                                                            AttendanceFinder attendanceFinder,
                                                            AuditTrail auditTrail,
                                                            ApplicationEventPublisher eventPublisher) {
        this.attendanceRepository = attendanceRepository;
        this.attendanceFinder = attendanceFinder;
        this.auditTrail = auditTrail;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public AttendanceResponse revert(Long attendanceId, String reason) {
        Attendance attendance = attendanceFinder.findOrThrow(attendanceId);
        AttendanceStatus revertedStatus = attendance.getStatus();
        LocalDateTime decidedAt = decidedAt(attendance);
        if (decidedAt == null) {
            throw new AttendanceJustificationNotDecidedException(attendanceId);
        }
        if (!AttendanceDecisionRevertWindow.isOpen(decidedAt, ApplicationTime.today())) {
            throw new AttendanceDecisionRevertWindowExpiredException(attendanceId);
        }
        attendance.reopenJustification();
        Attendance saved = attendanceRepository.save(attendance);
        eventPublisher.publishEvent(AttendanceStatusChangedEvent.of(saved));
        eventPublisher.publishEvent(AttendanceJustificationReopenedEvent.reopenedFor(saved));
        auditTrail.record(new AuditRecord(AuditAction.ATTENDANCE_CHANGE_DECISION_REVERTED,
                AuditEntityType.STUDENT, saved.studentId(),
                revertedStatus.name() + " " + saved.getClassDate(), saved.getStatus().name(), reason.trim()));
        return AttendanceResponse.from(saved);
    }

    private LocalDateTime decidedAt(Attendance attendance) {
        if (attendance.getStatus() == AttendanceStatus.JUSTIFIED && attendance.getJustificationReason() != null) {
            return attendance.getJustifiedAt();
        }
        return attendance.getStatus() == AttendanceStatus.ABSENT ? attendance.getJustificationRejectedAt() : null;
    }
}
