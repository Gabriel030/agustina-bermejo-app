package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.api.StudentAttendanceRiskPort;
import com.red_escuela.backend.identity.api.StudentCohortPort;
import com.red_escuela.backend.identity.api.StudentMissingDocumentsPort;
import com.red_escuela.backend.identity.dto.StudentResponse;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentPageReaderCohortTest {

    private final StudentRepository students = mock(StudentRepository.class);
    private final StudentAttendanceRiskPort risks = mock(StudentAttendanceRiskPort.class);
    private final StudentMissingDocumentsPort documents = mock(StudentMissingDocumentsPort.class);
    private final StudentCohortPort cohorts = mock(StudentCohortPort.class);
    private final StudentPageReader reader = new StudentPageReader(students, risks, documents, cohorts);

    private Student student(long id) {
        Person person = mock(Person.class);
        when(person.getName()).thenReturn("Ana");
        when(person.getLastname()).thenReturn("Perez");
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(id);
        when(student.getPerson()).thenReturn(person);
        return student;
    }

    @SuppressWarnings("unchecked")
    private void givenStudents(Student... found) {
        when(students.findAll(any(Specification.class), any(Pageable.class))).thenReturn(new PageImpl<>(List.of(found)));
        when(risks.riskByStudent(any())).thenReturn(Map.of());
        when(documents.missingRequiredDocumentsByStudent(any())).thenReturn(Map.of());
    }

    @Test
    void eachStudentCarriesTheCohortCodesOfItsProgramEnrollments() {
        givenStudents(student(1L), student(2L));
        when(cohorts.cohortCodesByStudent(any())).thenReturn(Map.of(1L, List.of("2020-1C", "2024-1C")));

        PageResponse<StudentResponse> page = reader.readPage(null, null, null, 0, 25, false, null, false, false);

        assertThat(page.items()).extracting(StudentResponse::cohortCodes)
                .containsExactly(List.of("2020-1C", "2024-1C"), List.of());
    }

    @Test
    void filtersByTheGivenCohortCode() {
        givenStudents(student(1L));
        when(cohorts.cohortCodesByStudent(any())).thenReturn(Map.of());
        when(cohorts.studentIdsWithCohortCode("2020-1C")).thenReturn(Set.of(1L));

        reader.readPage(null, null, null, 0, 25, false, " 2020-1C ", false, false);

        verify(cohorts).studentIdsWithCohortCode("2020-1C");
        verify(cohorts, never()).studentIdsWithoutCohort();
    }

    @Test
    void filtersByMissingCohortAndIgnoresTheCodeWhenAskedForWithoutCohort() {
        givenStudents(student(1L));
        when(cohorts.cohortCodesByStudent(any())).thenReturn(Map.of());
        when(cohorts.studentIdsWithoutCohort()).thenReturn(Set.of(1L));

        reader.readPage(null, null, null, 0, 25, false, "2020-1C", true, false);

        verify(cohorts).studentIdsWithoutCohort();
        verify(cohorts, never()).studentIdsWithCohortCode(any());
    }

    @Test
    void doesNotFilterWhenNoCohortIsGiven() {
        givenStudents(student(1L));
        when(cohorts.cohortCodesByStudent(any())).thenReturn(Map.of());

        reader.readPage(null, null, null, 0, 25, false, null, false, false);

        verify(cohorts, never()).studentIdsWithCohortCode(any());
        verify(cohorts, never()).studentIdsWithoutCohort();
    }

    @Test
    void filtersOutStudentsWithEveryRequiredDocumentWhenAskedForMissingDocuments() {
        givenStudents(student(1L));
        when(cohorts.cohortCodesByStudent(any())).thenReturn(Map.of());
        when(documents.studentIdsWithEveryRequiredDocument()).thenReturn(Set.of(2L));

        reader.readPage(null, null, null, 0, 25, false, null, false, true);

        verify(documents).studentIdsWithEveryRequiredDocument();
    }

    @Test
    void doesNotAskForCompleteStudentsWhenMissingDocumentsIsNotRequested() {
        givenStudents(student(1L));
        when(cohorts.cohortCodesByStudent(any())).thenReturn(Map.of());

        reader.readPage(null, null, null, 0, 25, false, null, false, false);

        verify(documents, never()).studentIdsWithEveryRequiredDocument();
    }
}
