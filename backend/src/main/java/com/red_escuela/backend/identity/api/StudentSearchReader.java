package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.identity.repository.StudentSpecifications;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class StudentSearchReader {

    private static final String STUDENT_ROLE = "ALUMNO";

    private final StudentRepository studentRepository;

    public StudentSearchReader(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public StudentSearchPage search(String query, int limit) {
        Specification<Student> spec = Specification
                .where(StudentSpecifications.withOnboardingStatus(StudentOnboardingStatus.CONFIRMADO))
                .and(StudentSpecifications.withRole(STUDENT_ROLE))
                .and(StudentSpecifications.withSearch(query));
        Page<Student> page = studentRepository.findAll(spec,
                PageRequest.of(0, limit, Sort.by("person.lastname", "person.name").and(Sort.by("id"))));
        return new StudentSearchPage(page.getContent().stream().map(StudentSearchReader::toHit).toList(), page.getTotalElements());
    }

    private static StudentSearchHit toHit(Student student) {
        var person = student.getPerson();
        return new StudentSearchHit(student.getId(), person.getName(), person.getLastname(), person.getDni(),
                person.getFile(), person.getStatus() != StatusType.ACTIVE);
    }
}
