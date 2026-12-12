package com.red_escuela.backend.evaluation.usecase.gradepublication;

import com.red_escuela.backend.evaluation.dto.GradePublicationDetailRow;
import com.red_escuela.backend.evaluation.dto.GradePublicationHistoryRow;
import com.red_escuela.backend.evaluation.dto.GradePublicationInboxFilter;
import com.red_escuela.backend.evaluation.dto.GradePublicationInboxRow;
import com.red_escuela.backend.evaluation.dto.GradePublicationInboxSummary;
import com.red_escuela.backend.evaluation.dto.GradePublicationSlotRequest;
import com.red_escuela.backend.evaluation.specialist.GradePublicationInboxReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ReadGradePublicationInboxService implements ReadGradePublicationInboxUseCase {

    private final GradePublicationInboxReader reader;

    public ReadGradePublicationInboxService(GradePublicationInboxReader reader) {
        this.reader = reader;
    }

    @Override
    public GradePublicationInboxSummary summary() {
        return reader.summary();
    }

    @Override
    public List<GradePublicationInboxRow> pending(GradePublicationInboxFilter filter) {
        return reader.pending(filter);
    }

    @Override
    public List<GradePublicationDetailRow> detail(GradePublicationSlotRequest slot) {
        return reader.detail(slot);
    }

    @Override
    public List<GradePublicationHistoryRow> history(GradePublicationSlotRequest slot) {
        return reader.history(slot);
    }
}
