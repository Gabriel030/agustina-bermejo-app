package com.red_escuela.backend.enrollment.usecase.informativesession;

import com.red_escuela.backend.enrollment.service.InformativeSessionAttendanceRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SetInformativeSessionAttendanceService implements SetInformativeSessionAttendanceUseCase {

    private final InformativeSessionAttendanceRecorder attendanceRecorder;

    public SetInformativeSessionAttendanceService(InformativeSessionAttendanceRecorder attendanceRecorder) {
        this.attendanceRecorder = attendanceRecorder;
    }

    @Override
    public void setAttendance(Long sessionId, Long registrantId, boolean attended) {
        attendanceRecorder.record(sessionId, registrantId, attended);
    }
}
