package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.StudentAttendanceRisk;
import com.red_escuela.backend.identity.api.StudentAttendanceRiskPort;
import com.red_escuela.backend.identity.api.StudentCareerPort;
import com.red_escuela.backend.identity.api.StudentCohortPort;
import com.red_escuela.backend.identity.api.StudentMissingDocumentsPort;
import com.red_escuela.backend.identity.dto.StudentResponse;
import com.red_escuela.backend.identity.dto.StudentSort;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.identity.repository.StudentSpecifications;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
    private final StudentCareerPort careerPort;

    public StudentPageReader(StudentRepository studentRepository, StudentAttendanceRiskPort attendanceRiskPort,
                             StudentMissingDocumentsPort missingDocumentsPort, StudentCohortPort cohortPort, StudentCareerPort careerPort) {
        this.studentRepository = studentRepository;
        this.attendanceRiskPort = attendanceRiskPort;
        this.missingDocumentsPort = missingDocumentsPort;
        this.cohortPort = cohortPort;
        this.careerPort = careerPort;
    }

    public Specification<Student> specificationOf(StatusType status, String onboardingStatus, String search,
                                                  String cohort, boolean withoutCohort) {
        return specificationOf(status, onboardingStatus, search, cohort, withoutCohort, false);
    }

    public Specification<Student> specificationOf(StatusType status, String onboardingStatus, String search,
                                                  String cohort, boolean withoutCohort, boolean missingDocuments) {
        return specificationOf(status, onboardingStatus, search, cohort, withoutCohort, missingDocuments, null);
    }

    public Specification<Student> specificationOf(StatusType status, String onboardingStatus, String search,
                                                  String cohort, boolean withoutCohort, boolean missingDocuments,
                                                  String career) {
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
        if (career != null && !career.isBlank()) {
            spec = spec.and(StudentSpecifications.withIdIn(careerPort.studentIdsWithCareerName(career.trim())));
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
                                                  String cohort, boolean withoutCohort, boolean missingDocuments,
                                                  String career, StudentSort sort) {
        Specification<Student> spec = specificationOf(status, onboardingStatus, search, cohort, withoutCohort, missingDocuments, career);

        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        Page<Student> students = studentRepository.findAll(spec,
                PageRequest.of(boundedPage, boundedSize, sort.toSort()));
        List<Long> studentIds = students.getContent().stream().map(Student::getId).toList();
        Map<Long, StudentAttendanceRisk> risks = attendanceRiskPort.riskByStudent(studentIds);
        Map<Long, List<String>> missingByStudent = missingDocumentsPort.missingRequiredDocumentsByStudent(studentIds);
        Map<Long, List<String>> cohortCodes = cohortPort.cohortCodesByStudent(studentIds);
        Map<Long, List<String>> careerNames = careerPort.careerNamesByStudent(studentIds);
        List<StudentResponse> items = students.getContent().stream()
                .map(student -> StudentResponse.from(student, includeWithdrawalReason,
                        risks.getOrDefault(student.getId(), StudentAttendanceRisk.NONE),
                        missingByStudent.getOrDefault(student.getId(), List.of()),
                        cohortCodes.getOrDefault(student.getId(), List.of()),
                        careerNames.getOrDefault(student.getId(), List.of()))).toList();
        return new PageResponse<>(items, boundedPage, boundedSize, students.getTotalElements());
    }
}
