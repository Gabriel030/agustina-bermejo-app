package com.red_escuela.backend.reports.usecase.studentroster;

import com.red_escuela.backend.enrollment.api.StudentRosterReader;
import com.red_escuela.backend.reports.domain.StudentConditionFilter;
import com.red_escuela.backend.reports.domain.StudentRosterEntry;
import com.red_escuela.backend.reports.dto.StudentRosterResponse;
import com.red_escuela.backend.reports.specialist.StudentConditionResolver;
import com.red_escuela.backend.reports.specialist.StudentRosterRows;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

import java.util.List;

@UseCase
public class GetStudentRosterService implements GetStudentRosterUseCase {

    private final StudentRosterReader reader;
    private final StudentConditionResolver conditionResolver;

    public GetStudentRosterService(StudentRosterReader reader, StudentConditionResolver conditionResolver) {
        this.reader = reader;
        this.conditionResolver = conditionResolver;
    }

    @Override
    public StudentRosterResponse getStudentRoster(StudentRosterFilter filter, int page, int size) {
        StudentConditionFilter conditionFilter = filter.conditionFilter();
        List<StudentRosterEntry> entries = conditionResolver.entriesOf(reader.read(filter.toQuery())).stream()
                .filter(entry -> conditionFilter.accepts(entry.condition()))
                .toList();
        PageResponse<StudentRosterResponse.Row> rows = PageResponse.of(
                entries.stream().map(StudentRosterRows::rosterResponseRowOf).toList(), page, size);
        return new StudentRosterResponse(rows.items(), rows.page(), rows.size(), rows.totalElements());
    }
}
