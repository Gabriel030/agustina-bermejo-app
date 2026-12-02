package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class StaffHasActiveTeachingAssignmentsException extends ConflictException {
    public StaffHasActiveTeachingAssignmentsException(int assignmentCount) {
        super("La persona tiene " + assignmentCount + " asignaciones docentes vigentes: reasignalas antes de cambiar su rol");
    }
}
