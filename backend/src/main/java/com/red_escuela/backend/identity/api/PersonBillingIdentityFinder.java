package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.exception.StudentNotFoundException;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.shared.domain.DocumentType;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PersonBillingIdentityFinder {

    private final StudentRepository studentRepository;
    private final MinorAgeChecker minorAgeChecker;

    public PersonBillingIdentityFinder(StudentRepository studentRepository, MinorAgeChecker minorAgeChecker) {
        this.studentRepository = studentRepository;
        this.minorAgeChecker = minorAgeChecker;
    }

    @Transactional(readOnly = true)
    public PersonBillingIdentity findByStudentId(Long studentId) {
        Student student = studentRepository.findById(studentId).orElseThrow(() -> new StudentNotFoundException(studentId));
        Person person = student.getPerson();
        return new PersonBillingIdentity(person.getId(), student.getId(), person.getName() + " " + person.getLastname(), dniOf(person),
                isMinor(person));
    }

    private String dniOf(Person person) {
        return person.getDocumentType() == DocumentType.DNI ? person.getDni() : null;
    }

    private boolean isMinor(Person person) {
        Optional<LocalDate> birthDate = Optional.ofNullable(person.getBirthDate());
        return birthDate.map(minorAgeChecker::isMinor).orElse(false);
    }
}
