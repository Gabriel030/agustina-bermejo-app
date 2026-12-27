package com.red_escuela.backend.graduation.certificate.regular.specialist;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.domain.EmailAddress;

import java.util.Optional;

public record RegularEnrollmentFacts(Student student, String titleKind, String titleName) {

    public String studentName() {
        return student.getPerson().getName() + " " + student.getPerson().getLastname();
    }

    public RequestedStudent requestedStudent() {
        Person person = student.getPerson();
        String email = Optional.ofNullable(person.getEmail()).map(EmailAddress::value).orElse(null);
        return new RequestedStudent(studentName(), email, person.getDni());
    }
}
