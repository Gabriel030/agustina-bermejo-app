package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.exception.StudentNotFoundException;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.repository.StudentSpecifications;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class StudentFinder {
    private final StudentRepository studentRepository;

    public StudentFinder(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public Student requireById(Long studentId) {
        return studentRepository.findById(studentId).orElseThrow(() -> new StudentNotFoundException(studentId));
    }

    @Transactional(readOnly = true)
    public Long requirePersonIdByStudentId(Long studentId) {
        return requireById(studentId).getPerson().getId();
    }

    @Transactional(readOnly = true)
    public Optional<Long> findIdByPersonId(Long personId) {
        return studentRepository.findByPerson_Id(personId).map(Student::getId);
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> findProspectIdsByPersonIds(Collection<Long> personIds) {
        if (personIds.isEmpty()) {
            return Map.of();
        }
        return studentRepository.findByPersonIdInAndOnboardingStatus(personIds, StudentOnboardingStatus.PROSPECTO).stream()
                .collect(Collectors.toMap(student -> student.getPerson().getId(), Student::getId));
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> findStudentIdsByPersonIds(Collection<Long> personIds) {
        if (personIds.isEmpty()) {
            return Map.of();
        }
        return studentRepository.findByPerson_IdIn(personIds).stream()
                .collect(Collectors.toMap(student -> student.getPerson().getId(), Student::getId));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Student requireByIdForUpdate(Long studentId) {
        return studentRepository.findByIdForUpdate(studentId).orElseThrow(() -> new StudentNotFoundException(studentId));
    }

    @Transactional(readOnly = true)
    public PageResponse<StudentOnboardingSummary> listProspectsPage(String search, int page, int size) {
        return pageOfProspects(StudentSpecifications.withProspectSearch(search), page, size);
    }

    @Transactional(readOnly = true)
    public PageResponse<StudentOnboardingSummary> listFunnelPage(String search, Collection<Long> restrictToIds,
                                                                 Collection<Long> alsoIncludedIds, int page, int size) {
        Specification<Student> inFunnel = StudentSpecifications.withOnboardingStatus(StudentOnboardingStatus.PROSPECTO)
                .or(StudentSpecifications.withIdIn(alsoIncludedIds));
        Specification<Student> matching = restrictToIds == null ? inFunnel
                : inFunnel.and(StudentSpecifications.withIdIn(restrictToIds));
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        Page<Student> students = studentRepository.findAll(matching.and(StudentSpecifications.withProspectSearch(search)),
                PageRequest.of(boundedPage, boundedSize, Sort.by("person.lastname", "person.name").and(Sort.by("id"))));
        return new PageResponse<>(students.getContent().stream().map(StudentOnboardingSummary::of).toList(),
                boundedPage, boundedSize, students.getTotalElements());
    }

    private PageResponse<StudentOnboardingSummary> pageOfProspects(Specification<Student> search, int page, int size) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        Page<Student> students = studentRepository.findAll(
                StudentSpecifications.withOnboardingStatus(StudentOnboardingStatus.PROSPECTO).and(search),
                PageRequest.of(boundedPage, boundedSize,
                        Sort.by("person.lastname", "person.name").and(Sort.by("id"))));
        return new PageResponse<>(students.getContent().stream().map(StudentOnboardingSummary::of).toList(),
                boundedPage, boundedSize, students.getTotalElements());
    }
}
