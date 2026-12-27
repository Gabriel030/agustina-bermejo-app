package com.red_escuela.backend.reports.domain;

import com.red_escuela.backend.enrollment.api.StudentRosterRowView;

public record StudentRosterEntry(StudentRosterRowView row, StudentCondition condition) {

    public boolean hasNoActiveSubjects() {
        return row.activeSubjectCount() == 0;
    }

    public boolean isRegularAndNotAttending() {
        return condition == StudentCondition.REGULAR && hasNoActiveSubjects();
    }
}
