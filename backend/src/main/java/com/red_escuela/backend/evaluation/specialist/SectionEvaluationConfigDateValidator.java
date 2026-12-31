package com.red_escuela.backend.evaluation.specialist;

import java.time.LocalDateTime;
import com.red_escuela.backend.academicstructure.api.HolidayFinder;
import com.red_escuela.backend.evaluation.dto.UpdateSectionEvaluationConfigRequest;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfig;
import com.red_escuela.backend.evaluation.exception.EvaluationDateOnHolidayException;
import com.red_escuela.backend.evaluation.exception.EvaluationDateOnSundayException;
import com.red_escuela.backend.evaluation.exception.FinalCallNotAfterLastExamException;
import com.red_escuela.backend.evaluation.exception.EvaluationDateOutsideTermException;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.Objects;
import java.util.stream.Stream;

@Service
public class SectionEvaluationConfigDateValidator {

    private final HolidayFinder holidayFinder;

    public SectionEvaluationConfigDateValidator(HolidayFinder holidayFinder) {
        this.holidayFinder = holidayFinder;
    }

    public void requireDatesWithinTermAndOffHolidays(SectionEvaluationConfig config, UpdateSectionEvaluationConfigRequest request) {
        LocalDateTime startsAt = config.periodStart();
        LocalDateTime endsAt = config.periodEnd();
        Stream.of(request.tp1DueDate(), request.tp2DueDate(), request.tp3DueDate(),
                        request.exam1Date(), request.exam2Date(), request.exam3Date(), request.exam4Date(),
                        request.finalCall1Date(), request.finalCall2Date())
                .forEach(date -> requireDateAllowed(startsAt, endsAt, date));
        requireFinalCallsAfterLastExam(
                Stream.of(request.exam1Date(), request.exam2Date(), request.exam3Date(), request.exam4Date()),
                Stream.of(request.finalCall1Date(), request.finalCall2Date()));
    }

    public void requireNoSundaysAndFinalCallsAfterLastExam(SectionEvaluationConfig config) {
        Stream.of(config.getTp1DueDate(), config.getTp2DueDate(), config.getTp3DueDate(),
                        config.getExam1Date(), config.getExam2Date(), config.getExam3Date(), config.getExam4Date(),
                        config.getFinalCall1Date(), config.getFinalCall2Date())
                .forEach(this::requireNotSunday);
        requireFinalCallsAfterLastExam(
                Stream.of(config.getExam1Date(), config.getExam2Date(), config.getExam3Date(), config.getExam4Date()),
                Stream.of(config.getFinalCall1Date(), config.getFinalCall2Date()));
    }

    private void requireFinalCallsAfterLastExam(Stream<LocalDate> examDates, Stream<LocalDate> finalCallDates) {
        examDates.filter(Objects::nonNull).max(Comparator.naturalOrder()).ifPresent(lastExam -> finalCallDates
                .filter(Objects::nonNull)
                .forEach(finalCall -> {
                    if (!finalCall.isAfter(lastExam)) {
                        throw new FinalCallNotAfterLastExamException(finalCall);
                    }
                }));
    }

    private void requireNotSunday(LocalDate date) {
        if (date != null && date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new EvaluationDateOnSundayException(date);
        }
    }

    private void requireDateAllowed(LocalDateTime startsAt, LocalDateTime endsAt, LocalDate date) {
        if (date == null) {
            return;
        }
        LocalDate start = startsAt != null ? startsAt.toLocalDate() : null;
        LocalDate end = endsAt != null ? endsAt.toLocalDate() : null;
        if ((start != null && date.isBefore(start)) || (end != null && date.isAfter(end))) {
            throw new EvaluationDateOutsideTermException(date);
        }
        if (holidayFinder.isHoliday(date)) {
            throw new EvaluationDateOnHolidayException(date);
        }
        requireNotSunday(date);
    }
}
