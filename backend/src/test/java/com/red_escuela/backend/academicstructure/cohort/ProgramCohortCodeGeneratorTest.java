package com.red_escuela.backend.academicstructure.cohort;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import com.red_escuela.backend.academicstructure.repository.TermRepository;
import com.red_escuela.backend.academicstructure.service.ProgramCohortCodeGenerator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProgramCohortCodeGeneratorTest {

    private static final Long PROGRAM_ID = 3L;
    private static final Long TERM_ID = 9L;

    private final ProgramCohortRepository cohorts = mock(ProgramCohortRepository.class);
    private final TermRepository terms = mock(TermRepository.class);
    private final ProgramCohortCodeGenerator generator = new ProgramCohortCodeGenerator(cohorts, terms);

    private void givenTermOfYear(Integer year) {
        Term term = mock(Term.class);
        when(term.getYear()).thenReturn(year);
        when(terms.findById(TERM_ID)).thenReturn(Optional.of(term));
    }

    @Test
    void firstIntakeOfTheTermYearIsOneC() {
        givenTermOfYear(2020);

        assertThat(generator.generate(PROGRAM_ID, TERM_ID, CohortIntake.FIRST, LocalDate.of(2020, 3, 1))).isEqualTo("2020-1C");
    }

    @Test
    void secondIntakeIsTwoC() {
        givenTermOfYear(2020);

        assertThat(generator.generate(PROGRAM_ID, TERM_ID, CohortIntake.SECOND, LocalDate.of(2020, 8, 1))).isEqualTo("2020-2C");
    }

    @Test
    void usesTheCursadaYearWhenTheTermHasNoYear() {
        givenTermOfYear(null);

        assertThat(generator.generate(PROGRAM_ID, TERM_ID, CohortIntake.FIRST, LocalDate.of(2021, 3, 1))).isEqualTo("2021-1C");
    }

    @Test
    void addsASequenceWhenTheProgramAlreadyHasTheCode() {
        givenTermOfYear(2020);
        when(cohorts.existsByProgramIdAndCode(PROGRAM_ID, "2020-1C")).thenReturn(true);
        when(cohorts.existsByProgramIdAndCode(PROGRAM_ID, "2020-1C-2")).thenReturn(true);

        assertThat(generator.generate(PROGRAM_ID, TERM_ID, CohortIntake.FIRST, LocalDate.of(2020, 3, 1))).isEqualTo("2020-1C-3");
    }
}
