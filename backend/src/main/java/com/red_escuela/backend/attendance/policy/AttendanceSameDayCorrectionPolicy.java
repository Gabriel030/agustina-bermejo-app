package com.red_escuela.backend.attendance.policy;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.attendance.entity.Attendance;

import java.time.LocalDate;

public class AttendanceSameDayCorrectionPolicy {

    public boolean allowsCorrection(Attendance attendance, Instructor instructor, LocalDate today) {
        return attendance.wasRecordedBy(instructor) && isCorrectableToday(attendance, today);
    }

    public boolean allowsCorrection(Attendance attendance, Person person, LocalDate today) {
        return attendance.wasRecordedBy(person) && isCorrectableToday(attendance, today);
    }

    private boolean isCorrectableToday(Attendance attendance, LocalDate today) {
        return attendance.getId() != null
                && attendance.isRecordableByInstructor()
                && attendance.getClassDate().equals(today);
    }
}
