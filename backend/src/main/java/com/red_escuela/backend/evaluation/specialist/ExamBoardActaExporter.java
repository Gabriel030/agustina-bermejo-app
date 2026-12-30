package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.ExamBoardActaFile;
import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationSummaryResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.exception.ExamBoardCanceledException;
import com.red_escuela.backend.shared.export.ExportFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ExamBoardActaExporter {

    private final ExamBoardManager examBoardManager;
    private final ExamBoardActaPdfWriter pdfWriter;
    private final ExamBoardActaWorkbookWriter workbookWriter;

    public ExamBoardActaExporter(ExamBoardManager examBoardManager, ExamBoardActaPdfWriter pdfWriter,
                                 ExamBoardActaWorkbookWriter workbookWriter) {
        this.examBoardManager = examBoardManager;
        this.pdfWriter = pdfWriter;
        this.workbookWriter = workbookWriter;
    }

    @Transactional(readOnly = true)
    public ExamBoardActaFile export(Long examBoardId, Long requiredTribunalInstructorId, ExportFormat format) {
        if (requiredTribunalInstructorId != null) {
            examBoardManager.requireTribunalMember(examBoardId, requiredTribunalInstructorId);
        }
        ExamBoard examBoard = examBoardManager.get(examBoardId);
        if (examBoard.getStatus() == ExamBoardStatus.CANCELED) {
            throw new ExamBoardCanceledException(examBoardId);
        }
        List<ExamBoardRegistrationSummaryResponse> registrants = examBoardManager.listRegistrantsWithDetail(examBoardId).stream()
                .filter(registrant -> !"WITHDRAWN".equals(registrant.status()))
                .toList();
        ExamBoardResponse board = ExamBoardResponse.from(examBoard);
        byte[] content = format == ExportFormat.XLSX ? workbookWriter.write(board, registrants) : pdfWriter.write(board, registrants);
        return new ExamBoardActaFile("acta-mesa-" + examBoardId + "." + format.extension(), content, format.contentType());
    }
}
