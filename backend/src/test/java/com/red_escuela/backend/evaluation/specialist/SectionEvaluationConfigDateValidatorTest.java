package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.HolidayFinder;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.evaluation.dto.UpdateSectionEvaluationConfigRequest;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfig;
import com.red_escuela.backend.evaluation.exception.EvaluationDateOnSundayException;
import com.red_escuela.backend.evaluation.exception.FinalCallNotAfterLastExamException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class SectionEvaluationConfigDateValidatorTest {

    private static final LocalDate MONDAY = LocalDate.of(2027, 3, 8);
    private static final LocalDate SATURDAY = LocalDate.of(2027, 3, 13);
    private static final LocalDate SUNDAY = LocalDate.of(2027, 3, 14);

    private final SectionEvaluationConfigDateValidator validator =
            new SectionEvaluationConfigDateValidator(mock(HolidayFinder.class));

    private static SectionEvaluationConfig configWith(LocalDate[] dates) {
        SubjectSection section = new SubjectSection();
        section.setTerm(new Term());
        SectionEvaluationConfig config = new SectionEvaluationConfig();
        config.setSubjectSection(section);
        config.setTp1DueDate(dates[0]);
        config.setTp2DueDate(dates[1]);
        config.setTp3DueDate(dates[2]);
        config.setExam1Date(dates[3]);
        config.setExam2Date(dates[4]);
        config.setExam3Date(dates[5]);
        config.setExam4Date(dates[6]);
        config.setFinalCall1Date(dates[7]);
        config.setFinalCall2Date(dates[8]);
        return config;
    }

    private static UpdateSectionEvaluationConfigRequest requestWith(LocalDate[] d) {
        return new UpdateSectionEvaluationConfigRequest(3, d[0], d[1], d[2], d[3], d[4], d[5], d[6], d[7], d[8]);
    }

    private static LocalDate[] noDates() {
        return new LocalDate[9];
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7, 8})
    void savingASundayIsRejectedForEveryDateField(int field) {
        LocalDate[] dates = noDates();
        dates[field] = SUNDAY;

        assertThatThrownBy(() -> validator.requireDatesWithinTermAndOffHolidays(configWith(noDates()), requestWith(dates)))
                .isInstanceOf(EvaluationDateOnSundayException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7, 8})
    void submittingAStoredSundayIsRejectedForEveryDateField(int field) {
        LocalDate[] dates = noDates();
        dates[field] = SUNDAY;

        assertThatThrownBy(() -> validator.requireNoSundaysAndFinalCallsAfterLastExam(configWith(dates)))
                .isInstanceOf(EvaluationDateOnSundayException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7, 8})
    void saturdayIsAllowedForEveryDateField(int field) {
        LocalDate[] dates = noDates();
        dates[field] = SATURDAY;

        assertThatCode(() -> validator.requireDatesWithinTermAndOffHolidays(configWith(noDates()), requestWith(dates)))
                .doesNotThrowAnyException();
        assertThatCode(() -> validator.requireNoSundaysAndFinalCallsAfterLastExam(configWith(dates)))
                .doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 4, 5, 6})
    void eachFinalCallMustBeStrictlyAfterWhicheverExamIsTheLast(int lastExamField) {
        for (int finalCallField : new int[]{7, 8}) {
            LocalDate[] dates = noDates();
            dates[3] = MONDAY;
            dates[4] = MONDAY;
            dates[5] = MONDAY;
            dates[6] = MONDAY;
            dates[lastExamField] = MONDAY.plusDays(2);
            dates[finalCallField] = MONDAY.plusDays(2);

            assertThatThrownBy(() -> validator.requireDatesWithinTermAndOffHolidays(configWith(noDates()), requestWith(dates)))
                    .isInstanceOf(FinalCallNotAfterLastExamException.class);
            assertThatThrownBy(() -> validator.requireNoSundaysAndFinalCallsAfterLastExam(configWith(dates)))
                    .isInstanceOf(FinalCallNotAfterLastExamException.class);

            dates[finalCallField] = MONDAY.plusDays(3);
            assertThatCode(() -> validator.requireDatesWithinTermAndOffHolidays(configWith(noDates()), requestWith(dates)))
                    .doesNotThrowAnyException();
            assertThatCode(() -> validator.requireNoSundaysAndFinalCallsAfterLastExam(configWith(dates)))
                    .doesNotThrowAnyException();
        }
    }

    @Test
    void finalCallsWithoutAnyExamDateAreAccepted() {
        LocalDate[] dates = noDates();
        dates[7] = MONDAY;

        assertThatCode(() -> validator.requireNoSundaysAndFinalCallsAfterLastExam(configWith(dates)))
                .doesNotThrowAnyException();
    }
}
