package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.attendance.dto.AbsenceTypeAssignmentResponse;
import com.red_escuela.backend.attendance.entity.AbsenceType;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.exception.AbsenceTypeInactiveException;
import com.red_escuela.backend.attendance.exception.AbsenceTypeNotFoundException;
import com.red_escuela.backend.attendance.exception.AttendanceNotAbsenceException;
import com.red_escuela.backend.attendance.repository.AbsenceTypeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AbsenceTypeAssigner {
    private final AttendanceFinder attendanceFinder;
    private final AbsenceTypeRepository absenceTypeRepository;

    public AbsenceTypeAssigner(AttendanceFinder attendanceFinder, AbsenceTypeRepository absenceTypeRepository) {
        this.attendanceFinder = attendanceFinder;
        this.absenceTypeRepository = absenceTypeRepository;
    }

    @Transactional
    public AbsenceTypeAssignmentResponse assign(Long attendanceId, Long absenceTypeId) {
        Attendance attendance = attendanceFinder.findOrThrow(attendanceId);
        if (!attendance.isAbsenceRecord()) {
            throw new AttendanceNotAbsenceException();
        }
        if (absenceTypeId == null) {
            attendance.setAbsenceType(null);
            return new AbsenceTypeAssignmentResponse(attendanceId, null, null);
        }
        AbsenceType type = absenceTypeRepository.findById(absenceTypeId)
                .orElseThrow(() -> new AbsenceTypeNotFoundException(absenceTypeId));
        boolean unchanged = attendance.getAbsenceType() != null && attendance.getAbsenceType().getId().equals(absenceTypeId);
        if (!type.isActive() && !unchanged) {
            throw new AbsenceTypeInactiveException(type.getName());
        }
        attendance.setAbsenceType(type);
        return new AbsenceTypeAssignmentResponse(attendanceId, type.getId(), type.getName());
    }
}
