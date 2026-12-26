package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.StudentAttendanceRisk;
import com.red_escuela.backend.identity.api.StudentAttendanceRiskPort;
import com.red_escuela.backend.identity.api.StudentCareerPort;
import com.red_escuela.backend.identity.api.StudentCohortPort;
import com.red_escuela.backend.identity.api.StudentMissingDocumentsPort;
import com.red_escuela.backend.identity.api.StudentProgramEnrollmentStatus;
import com.red_escuela.backend.identity.dto.StudentResponse;
import com.red_escuela.backend.identity.dto.StudentSexFilter;
import com.red_escuela.backend.identity.dto.StudentSort;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.identity.repository.StudentSpecifications;
import com.red_escuela.backend.shared.time.ApplicationTime;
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

    public Specification<Student> specificationOf(StudentSearchFilters filters) {
        StudentOnboardingStatus effectiveOnboarding = filters.onboardingStatus() == null
                ? StudentOnboardingStatus.CONFIRMADO
                : StudentOnboardingStatus.valueOf(filters.onboardingStatus());

        Specification<Student> spec = Specification
                .where(StudentSpecifications.withPersonStatus(filters.status()))
                .and(StudentSpecifications.withOnboardingStatus(effectiveOnboarding))
                .and(StudentSpecifications.withSearch(filters.search()));
        String cohort = filters.cohort();
        String career = filters.career();
        if (filters.withoutCohort()) {
            spec = spec.and(StudentSpecifications.withIdIn(cohortPort.studentIdsWithoutCohort()));
        } else if (cohort != null && !cohort.isBlank()) {
            spec = spec.and(StudentSpecifications.withIdIn(cohortPort.studentIdsWithCohortCode(cohort.trim())));
        }
        if (career != null && !career.isBlank()) {
            spec = spec.and(StudentSpecifications.withIdIn(careerPort.studentIdsWithCareerName(career.trim())));
        }
        if (filters.programId() != null || filters.enrollmentStatus() != null) {
            spec = spec.and(StudentSpecifications.withIdIn(
                    careerPort.studentIdsWithProgramEnrollment(filters.programId(), enrollmentStatusOf(filters))));
        }
        if (filters.ageFrom() != null || filters.ageTo() != null) {
            spec = spec.and(StudentSpecifications.withAgeBetween(filters.ageFrom(), filters.ageTo(), ApplicationTime.today()));
        }
        if (filters.sex() != null) {
            spec = spec.and(filters.sex() == StudentSexFilter.NO_DATA
                    ? StudentSpecifications.withSexMissingOrOutside(StudentSexFilter.knownStoredCodes())
                    : StudentSpecifications.withSexIn(filters.sex().storedCodes()));
        }
        if (filters.missingDocuments()) {
            spec = spec.and(StudentSpecifications.withIdNotIn(missingDocumentsPort.studentIdsWithEveryRequiredDocument()));
        }
        if (effectiveOnboarding == StudentOnboardingStatus.CONFIRMADO) {
            spec = spec.and(StudentSpecifications.withRole(STUDENT_ROLE));
        }
        return spec;
    }

    private static StudentProgramEnrollmentStatus enrollmentStatusOf(StudentSearchFilters filters) {
        return filters.enrollmentStatus() == null ? null : StudentProgramEnrollmentStatus.valueOf(filters.enrollmentStatus());
    }

    public PageResponse<StudentResponse> readPage(StudentSearchFilters filters, int page, int size,
                                                  boolean includeWithdrawalReason, StudentSort sort) {
        Specification<Student> spec = specificationOf(filters);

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
