package com.red_escuela.backend.reports.usecase.studentroster;

import com.red_escuela.backend.enrollment.api.StudentRosterQuery;
import com.red_escuela.backend.enrollment.api.StudentRosterSort;
import com.red_escuela.backend.reports.domain.StudentConditionFilter;

import java.util.Locale;

public record StudentRosterFilter(Long planId, Long cohortId, Integer entryYear, String search, String condition, String sort) {

    public StudentRosterQuery toQuery() {
        StudentRosterSort order = sort == null || sort.isBlank() ? null : StudentRosterSort.valueOf(sort.trim().toUpperCase(Locale.ROOT));
        return new StudentRosterQuery(planId, cohortId, entryYear, search, order);
    }

    public StudentConditionFilter conditionFilter() {
        return StudentConditionFilter.parse(condition);
    }
}
