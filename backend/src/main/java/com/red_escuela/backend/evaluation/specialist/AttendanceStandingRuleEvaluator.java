package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.attendance.api.AttendanceStanding;
import com.red_escuela.backend.evaluation.rules.AttendanceEvaluation;
import com.red_escuela.backend.evaluation.rules.AttendanceRuleSet;
import com.red_escuela.backend.evaluation.rules.AttendanceRuleSetEvaluator;
import com.red_escuela.backend.evaluation.rules.AttendanceSheet;
import com.red_escuela.backend.evaluation.rules.DefaultAttendanceRuleSet;
import com.red_escuela.backend.shared.domain.Percentage;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Optional;

@Component
public class AttendanceStandingRuleEvaluator {

    private static final Percentage NO_ABSENCES = Percentage.ofPoints(BigDecimal.ZERO);

    private final AttendanceRuleSetEvaluator evaluator = new AttendanceRuleSetEvaluator();

    public AttendanceEvaluation evaluate(AttendanceRuleSet ruleSet, AttendanceStanding standing) {
        return evaluator.evaluate(ruleSet, sheetOf(standing));
    }

    public Optional<AttendanceEvaluation> evaluateWithSectionLimit(AttendanceStanding standing) {
        if (!standing.calculable()) {
            return Optional.empty();
        }
        AttendanceRuleSet template = DefaultAttendanceRuleSet.of(standing.maxAbsencePercent());
        return Optional.of(evaluate(template, standing));
    }

    private static AttendanceSheet sheetOf(AttendanceStanding standing) {
        Percentage absencePercent = Optional.ofNullable(standing.absencePercent()).orElse(NO_ABSENCES);
        return new AttendanceSheet(absencePercent, standing.reinstated());
    }
}
