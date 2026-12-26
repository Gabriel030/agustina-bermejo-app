package com.red_escuela.backend.reports.usecase.regularnotattending;

import com.red_escuela.backend.enrollment.api.StudentRosterReader;
import com.red_escuela.backend.reports.domain.StudentRosterEntry;
import com.red_escuela.backend.reports.dto.RegularNotAttendingResponse;
import com.red_escuela.backend.reports.specialist.StudentConditionResolver;
import com.red_escuela.backend.reports.specialist.StudentRosterRows;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

import java.util.List;

@UseCase
public class GetRegularNotAttendingService implements GetRegularNotAttendingUseCase {

    private final StudentRosterReader reader;
    private final StudentConditionResolver conditionResolver;

    public GetRegularNotAttendingService(StudentRosterReader reader, StudentConditionResolver conditionResolver) {
        this.reader = reader;
        this.conditionResolver = conditionResolver;
    }

    @Override
    public RegularNotAttendingResponse getRegularNotAttending(RegularNotAttendingFilter filter, int page, int size) {
        List<StudentRosterEntry> entries = conditionResolver.entriesOf(reader.read(filter.toQuery())).stream()
                .filter(StudentRosterEntry::isRegularAndNotAttending)
                .toList();
        PageResponse<RegularNotAttendingResponse.Row> rows = PageResponse.of(
                entries.stream().map(StudentRosterRows::regularNotAttendingResponseRowOf).toList(), page, size);
        return new RegularNotAttendingResponse(rows.items(), rows.page(), rows.size(), rows.totalElements());
    }
}
