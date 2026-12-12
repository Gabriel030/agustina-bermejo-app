package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.domain.Currency;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProgramEnrollmentFinderBillingTest {

    private final ProgramEnrollmentRepository repository = mock(ProgramEnrollmentRepository.class);
    private final ProgramEnrollmentFinder finder = new ProgramEnrollmentFinder(repository);

    private ProgramEnrollment enrollment(Long id, ProgramEnrollmentStatus status, ProgramCohort cohort) {
        Student student = new Student();
        student.setId(41L);
        Program program = new Program();
        program.setId(3L);
        program.setCurrency(Currency.ARS);
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setId(id);
        enrollment.setStudent(student);
        enrollment.setProgram(program);
        enrollment.setStatus(status);
        enrollment.setEnrollmentDate(LocalDateTime.of(2027, 5, 20, 10, 0));
        enrollment.setProgramCohort(cohort);
        enrollment.setCurrentBillingTemplateId(77L);
        return enrollment;
    }

    private ProgramCohort cohortStartingOn(LocalDate cursadaStart) {
        ProgramCohort cohort = new ProgramCohort();
        cohort.setId(8L);
        cohort.setTemplateId(55L);
        cohort.setCursadaStart(cursadaStart);
        return cohort;
    }

    @Test
    void theBillingRecordCarriesTheExactCursadaStartOfTheCohortAndNothingElseShiftsTheEntryMonth() {
        when(repository.findById(10L)).thenReturn(Optional.of(enrollment(10L, ProgramEnrollmentStatus.ENROLLED, cohortStartingOn(LocalDate.of(2027, 3, 31)))));

        ProgramEnrollmentBilling billing = finder.requireBilling(10L);

        assertThat(billing.cohortCursadaStart()).isEqualTo(LocalDate.of(2027, 3, 31));
        assertThat(billing.entryMonth()).isEqualTo(YearMonth.of(2027, 3));
        assertThat(billing.cohortId()).isEqualTo(8L);
        assertThat(billing.cohortTemplateId()).isEqualTo(55L);
        assertThat(billing.currentBillingTemplateId()).isEqualTo(77L);
        assertThat(billing.programId()).isEqualTo(3L);
        assertThat(billing.studentId()).isEqualTo(41L);
    }

    @Test
    void theEntryMonthOfAnEnrollmentWithoutCohortIsTheMonthOfItsEnrollmentDate() {
        when(repository.findById(10L)).thenReturn(Optional.of(enrollment(10L, ProgramEnrollmentStatus.ENROLLED, null)));

        ProgramEnrollmentBilling billing = finder.requireBilling(10L);

        assertThat(billing.hasCohort()).isFalse();
        assertThat(billing.entryMonth()).isEqualTo(YearMonth.of(2027, 5));
    }

    @Test
    void onlyTheIdsInTheRequestedStatusesAreReturnedInAscendingOrder() {
        when(repository.findAllById(List.of(30L, 10L, 20L, 40L))).thenReturn(List.of(
                enrollment(30L, ProgramEnrollmentStatus.PAUSED, null), enrollment(10L, ProgramEnrollmentStatus.ENROLLED, null),
                enrollment(20L, ProgramEnrollmentStatus.WITHDRAWN, null), enrollment(40L, ProgramEnrollmentStatus.COMPLETED, null)));

        List<Long> ids = finder.findIdsInStatuses(List.of(30L, 10L, 20L, 40L), List.of(ProgramEnrollmentStatus.ENROLLED, ProgramEnrollmentStatus.PAUSED));

        assertThat(ids).containsExactly(10L, 30L);
    }
}
