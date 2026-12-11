package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.StudentAttendanceRisk;
import com.red_escuela.backend.identity.api.StudentAttendanceRiskPort;
import com.red_escuela.backend.identity.api.StudentCohortPort;
import com.red_escuela.backend.identity.api.StudentMissingDocumentsPort;
import com.red_escuela.backend.identity.dto.StudentResponse;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.identity.repository.StudentSpecifications;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class StudentPageReader {

    private static final String STUDENT_ROLE = "ALUMNO";

    private final StudentRepository studentRepository;

    private final StudentAttendanceRiskPort attendanceRiskPort;
    private final StudentMissingDocumentsPort missingDocumentsPort;
    private final StudentCohortPort cohortPort;

    public StudentPageReader(StudentRepository studentRepository, StudentAttendanceRiskPort attendanceRiskPort,
                             StudentMissingDocumentsPort missingDocumentsPort, StudentCohortPort cohortPort) {
        this.studentRepository = studentRepository;
        this.attendanceRiskPort = attendanceRiskPort;
        this.missingDocumentsPort = missingDocumentsPort;
        this.cohortPort = cohortPort;
    }

    public Specification<Student> specificationOf(StatusType status, String onboardingStatus, String search,
                                                  String cohort, boolean withoutCohort) {
        return specificationOf(status, onboardingStatus, search, cohort, withoutCohort, false);
    }

    public Specification<Student> specificationOf(StatusType status, String onboardingStatus, String search,
                                                  String cohort, boolean withoutCohort, boolean missingDocuments) {
        StudentOnboardingStatus effectiveOnboarding = onboardingStatus == null
                ? StudentOnboardingStatus.CONFIRMADO
                : StudentOnboardingStatus.valueOf(onboardingStatus);

        Specification<Student> spec = Specification
                .where(StudentSpecifications.withPersonStatus(status))
                .and(StudentSpecifications.withOnboardingStatus(effectiveOnboarding))
                .and(StudentSpecifications.withSearch(search));
        if (withoutCohort) {
            spec = spec.and(StudentSpecifications.withIdIn(cohortPort.studentIdsWithoutCohort()));
        } else if (cohort != null && !cohort.isBlank()) {
            spec = spec.and(StudentSpecifications.withIdIn(cohortPort.studentIdsWithCohortCode(cohort.trim())));
        }
        if (missingDocuments) {
            spec = spec.and(StudentSpecifications.withIdNotIn(missingDocumentsPort.studentIdsWithEveryRequiredDocument()));
        }
        if (effectiveOnboarding == StudentOnboardingStatus.CONFIRMADO) {
            spec = spec.and(StudentSpecifications.withRole(STUDENT_ROLE));
        }
        return spec;
    }

    public PageResponse<StudentResponse> readPage(StatusType status, String onboardingStatus, String search,
                                                  int page, int size, boolean includeWithdrawalReason,
                                                  String cohort, boolean withoutCohort, boolean missingDocuments) {
        Specification<Student> spec = specificationOf(status, onboardingStatus, search, cohort, withoutCohort, missingDocuments);

        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        Page<Student> students = studentRepository.findAll(spec,
                PageRequest.of(boundedPage, boundedSize, Sort.by("person.lastname", "person.name").and(Sort.by("id"))));
        List<Long> studentIds = students.getContent().stream().map(Student::getId).toList();
        Map<Long, StudentAttendanceRisk> risks = attendanceRiskPort.riskByStudent(studentIds);
        Map<Long, List<String>> missingByStudent = missingDocumentsPort.missingRequiredDocumentsByStudent(studentIds);
        Map<Long, List<String>> cohortCodes = cohortPort.cohortCodesByStudent(studentIds);
        List<StudentResponse> items = students.getContent().stream()
                .map(student -> StudentResponse.from(student, includeWithdrawalReason,
                        risks.getOrDefault(student.getId(), StudentAttendanceRisk.NONE),
                        missingByStudent.getOrDefault(student.getId(), List.of()),
                        cohortCodes.getOrDefault(student.getId(), List.of()))).toList();
        return new PageResponse<>(items, boundedPage, boundedSize, students.getTotalElements());
    }
}
