package com.red_escuela.backend.academicstructure.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

import java.util.List;

public class ClassroomCapacityBelowSectionsException extends ConflictException {
    public ClassroomCapacityBelowSectionsException(Long id, Integer capacity, List<String> sectionNames) {
        super("La capacidad " + capacity + " del aula " + id + " no alcanza para estas comisiones: " + String.join(", ", sectionNames));
    }
}
