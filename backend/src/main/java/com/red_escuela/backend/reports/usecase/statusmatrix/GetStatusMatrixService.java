package com.red_escuela.backend.reports.usecase.statusmatrix;

import com.red_escuela.backend.enrollment.api.StatusMatrixReader;
import com.red_escuela.backend.enrollment.api.StatusMatrixView;
import com.red_escuela.backend.reports.dto.StatusMatrixResponse;
import com.red_escuela.backend.reports.specialist.StatusMatrixRows;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.pagination.PageResponse;

@UseCase
public class GetStatusMatrixService implements GetStatusMatrixUseCase {

    private final StatusMatrixReader reader;

    public GetStatusMatrixService(StatusMatrixReader reader) {
        this.reader = reader;
    }

    @Override
    public StatusMatrixResponse getStatusMatrix(StatusMatrixFilter filter, int page, int size) {
        StatusMatrixView view = reader.read(filter.toQuery());
        PageResponse<StatusMatrixResponse.Row> rows = PageResponse.of(
                view.rows().stream().map(StatusMatrixRows::responseRowOf).toList(), page, size);
        return new StatusMatrixResponse(view.subjects().stream()
                .map(subject -> new StatusMatrixResponse.Subject(subject.subjectId(), subject.name(), subject.curricularYear(),
                        subject.elective()))
                .toList(), rows.items(), rows.page(), rows.size(), rows.totalElements());
    }
}
