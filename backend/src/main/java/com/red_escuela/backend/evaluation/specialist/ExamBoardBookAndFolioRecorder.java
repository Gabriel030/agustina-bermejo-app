package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.exception.ExamBoardCanceledException;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExamBoardBookAndFolioRecorder {

    private final ExamBoardRepository examBoardRepository;

    public ExamBoardBookAndFolioRecorder(ExamBoardRepository examBoardRepository) {
        this.examBoardRepository = examBoardRepository;
    }

    @Transactional
    public ExamBoard record(Long examBoardId, String bookNumber, String folioNumber) {
        ExamBoard examBoard = examBoardRepository.findById(examBoardId)
                .orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
        if (examBoard.getStatus() == ExamBoardStatus.CANCELED) {
            throw new ExamBoardCanceledException(examBoardId);
        }
        examBoard.recordBookAndFolio(blankToNull(bookNumber), blankToNull(folioNumber));
        return examBoardRepository.save(examBoard);
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
