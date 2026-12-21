package com.red_escuela.backend.enrollment.usecase.informativesession;

public interface SetInformativeSessionAttendanceUseCase {
    void setAttendance(Long sessionId, Long registrantId, boolean attended);
}
