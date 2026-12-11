package com.red_escuela.backend.academicrecord.dto;

public record PeopleSearchAccessResponse(boolean students, boolean prospects, boolean staff) {

    public boolean any() {
        return students || prospects || staff;
    }
}
