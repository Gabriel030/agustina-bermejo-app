package com.red_escuela.backend.attendance.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class AbsenceTypeInUseException extends ConflictException {
    public AbsenceTypeInUseException(String name) {
        super("El tipo de inasistencia «" + name + "» ya se usó en inasistencias registradas: no se puede cambiar su ponderación, desactivalo y creá uno nuevo");
    }
}
