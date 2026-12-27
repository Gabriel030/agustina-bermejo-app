package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.repository.StudentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class PersonIdentityFinder {

    private final StudentRepository studentRepository;

    public PersonIdentityFinder(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public Map<Long, PersonIdentityView> findByStudentIds(Collection<Long> studentIds) {
        if (studentIds.isEmpty()) {
            return Map.of();
        }
        return studentRepository.findAllById(studentIds).stream()
                .collect(Collectors.toMap(Student::getId, this::viewOf));
    }

    private PersonIdentityView viewOf(Student student) {
        Person person = student.getPerson();
        return new PersonIdentityView(person.getId(), student.getId(), person.getName(), person.getLastname(), person.getDni(),
                person.getEmail() == null ? null : person.getEmail().value());
    }
}
