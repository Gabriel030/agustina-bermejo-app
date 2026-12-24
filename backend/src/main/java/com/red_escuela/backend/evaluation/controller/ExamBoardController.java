package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.dto.AssignTribunalRequest;
import com.red_escuela.backend.evaluation.dto.CreateExamBoardRequest;
import com.red_escuela.backend.evaluation.dto.ExamBoardListFilter;
import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationSummaryResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardTribunalChangeResponse;
import com.red_escuela.backend.evaluation.dto.ReplaceExamBoardTribunalRequest;
import com.red_escuela.backend.evaluation.dto.UpdateExamBoardBookAndFolioRequest;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.usecase.examboard.AssignExamBoardTribunalCommand;
import com.red_escuela.backend.evaluation.usecase.examboard.AssignExamBoardTribunalUseCase;
import com.red_escuela.backend.evaluation.usecase.examboard.CloseExamBoardUseCase;
import com.red_escuela.backend.evaluation.usecase.examboard.CreateExamBoardUseCase;
import com.red_escuela.backend.evaluation.usecase.examboard.GetExamBoardUseCase;
import com.red_escuela.backend.evaluation.usecase.examboard.ListExamBoardRegistrantsUseCase;
import com.red_escuela.backend.evaluation.usecase.examboard.ListExamBoardTribunalChangesUseCase;
import com.red_escuela.backend.evaluation.usecase.examboard.ListExamBoardsUseCase;
import com.red_escuela.backend.evaluation.usecase.examboard.RecordExamBoardBookAndFolioCommand;
import com.red_escuela.backend.evaluation.usecase.examboard.RecordExamBoardBookAndFolioUseCase;
import com.red_escuela.backend.evaluation.usecase.examboard.ReplaceExamBoardTribunalCommand;
import com.red_escuela.backend.evaluation.usecase.examboard.ReplaceExamBoardTribunalUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ExamBoardController {

    private final CreateExamBoardUseCase createExamBoardUseCase;
    private final ListExamBoardsUseCase listExamBoardsUseCase;
    private final GetExamBoardUseCase getExamBoardUseCase;
    private final AssignExamBoardTribunalUseCase assignExamBoardTribunalUseCase;
    private final CloseExamBoardUseCase closeExamBoardUseCase;
    private final ListExamBoardRegistrantsUseCase listExamBoardRegistrantsUseCase;
    private final ReplaceExamBoardTribunalUseCase replaceExamBoardTribunalUseCase;
    private final ListExamBoardTribunalChangesUseCase listExamBoardTribunalChangesUseCase;
    private final RecordExamBoardBookAndFolioUseCase recordExamBoardBookAndFolioUseCase;

    public ExamBoardController(
            CreateExamBoardUseCase createExamBoardUseCase,
            ListExamBoardsUseCase listExamBoardsUseCase,
            GetExamBoardUseCase getExamBoardUseCase,
            AssignExamBoardTribunalUseCase assignExamBoardTribunalUseCase,
            CloseExamBoardUseCase closeExamBoardUseCase,
            ListExamBoardRegistrantsUseCase listExamBoardRegistrantsUseCase,
            ReplaceExamBoardTribunalUseCase replaceExamBoardTribunalUseCase,
            ListExamBoardTribunalChangesUseCase listExamBoardTribunalChangesUseCase,
            RecordExamBoardBookAndFolioUseCase recordExamBoardBookAndFolioUseCase) {
        this.createExamBoardUseCase = createExamBoardUseCase;
        this.listExamBoardsUseCase = listExamBoardsUseCase;
        this.getExamBoardUseCase = getExamBoardUseCase;
        this.assignExamBoardTribunalUseCase = assignExamBoardTribunalUseCase;
        this.closeExamBoardUseCase = closeExamBoardUseCase;
        this.listExamBoardRegistrantsUseCase = listExamBoardRegistrantsUseCase;
        this.replaceExamBoardTribunalUseCase = replaceExamBoardTribunalUseCase;
        this.listExamBoardTribunalChangesUseCase = listExamBoardTribunalChangesUseCase;
        this.recordExamBoardBookAndFolioUseCase = recordExamBoardBookAndFolioUseCase;
    }

    @PostMapping("/exam-boards")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "evaluation.manage_exam_boards")
    public ExamBoardResponse create(@Valid @RequestBody CreateExamBoardRequest request) {
        return createExamBoardUseCase.create(request);
    }

    @GetMapping("/exam-boards")
    @RequiresPermission(code = "evaluation.read_exam_boards")
    public List<ExamBoardResponse> list(@RequestParam(required = false) ExamBoardStatus status) {
        return listExamBoardsUseCase.list(new ExamBoardListFilter(status));
    }

    @GetMapping("/exam-boards/{id}")
    @RequiresPermission(code = "evaluation.read_exam_boards")
    public ExamBoardResponse get(@PathVariable Long id) {
        return getExamBoardUseCase.get(id);
    }

    @PostMapping("/exam-boards/{id}/tribunal")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "evaluation.manage_exam_boards")
    public void assignTribunal(@PathVariable Long id, @Valid @RequestBody AssignTribunalRequest request) {
        assignExamBoardTribunalUseCase.assign(new AssignExamBoardTribunalCommand(id, request.instructorId()));
    }

    @PutMapping("/exam-boards/{id}/tribunal")
    @RequiresPermission(code = "evaluation.manage_exam_boards")
    public ExamBoardResponse replaceTribunal(@PathVariable Long id, @Valid @RequestBody ReplaceExamBoardTribunalRequest request) {
        return replaceExamBoardTribunalUseCase.replace(new ReplaceExamBoardTribunalCommand(id, request));
    }

    @GetMapping("/exam-boards/{id}/tribunal-changes")
    @RequiresPermission(code = "evaluation.read_exam_boards")
    public List<ExamBoardTribunalChangeResponse> listTribunalChanges(@PathVariable Long id) {
        return listExamBoardTribunalChangesUseCase.list(id);
    }

    @PutMapping("/exam-boards/{id}/book-and-folio")
    @RequiresPermission(code = "evaluation.manage_exam_boards")
    public ExamBoardResponse recordBookAndFolio(@PathVariable Long id, @Valid @RequestBody UpdateExamBoardBookAndFolioRequest request) {
        return recordExamBoardBookAndFolioUseCase.record(new RecordExamBoardBookAndFolioCommand(id, request));
    }

    @PostMapping("/exam-boards/{id}/close")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "evaluation.close_exam_board")
    public void close(@PathVariable Long id) {
        closeExamBoardUseCase.close(id);
    }

    @GetMapping("/exam-boards/{id}/registrations")
    @RequiresPermission(code = "evaluation.read_exam_boards")
    public List<ExamBoardRegistrationSummaryResponse> listRegistrants(@PathVariable Long id) {
        return listExamBoardRegistrantsUseCase.list(id);
    }
}
