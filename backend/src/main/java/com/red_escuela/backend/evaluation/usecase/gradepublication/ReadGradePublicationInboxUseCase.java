package com.red_escuela.backend.evaluation.usecase.gradepublication;

import com.red_escuela.backend.evaluation.dto.GradePublicationDetailRow;
import com.red_escuela.backend.evaluation.dto.GradePublicationHistoryRow;
import com.red_escuela.backend.evaluation.dto.GradePublicationInboxFilter;
import com.red_escuela.backend.evaluation.dto.GradePublicationInboxRow;
import com.red_escuela.backend.evaluation.dto.GradePublicationInboxSummary;
import com.red_escuela.backend.evaluation.dto.GradePublicationSlotRequest;

import java.util.List;

public interface ReadGradePublicationInboxUseCase {
    GradePublicationInboxSummary summary();

    List<GradePublicationInboxRow> pending(GradePublicationInboxFilter filter);

    List<GradePublicationDetailRow> detail(GradePublicationSlotRequest slot);

    List<GradePublicationHistoryRow> history(GradePublicationSlotRequest slot);
}
