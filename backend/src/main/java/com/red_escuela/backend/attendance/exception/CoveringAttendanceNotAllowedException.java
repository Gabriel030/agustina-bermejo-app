package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class CoveringAttendanceNotAllowedException extends ConflictException {
    public CoveringAttendanceNotAllowedException(String message) {
        super(message);
    }
}
