package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.dto.ExamBoardActaFile;
import com.red_escuela.backend.evaluation.usecase.examboard.GenerateExamBoardActaCommand;
import com.red_escuela.backend.evaluation.usecase.examboard.GenerateExamBoardActaUseCase;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ExamBoardActaController {

    private final GenerateExamBoardActaUseCase generateActaUseCase;

    public ExamBoardActaController(GenerateExamBoardActaUseCase generateActaUseCase) {
        this.generateActaUseCase = generateActaUseCase;
    }

    @GetMapping("/exam-boards/{id}/acta")
    @ApiResponse(responseCode = "200", content = {
            @Content(mediaType = "application/pdf", schema = @Schema(type = "string", format = "binary")),
            @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", schema = @Schema(type = "string", format = "binary"))})
    @RequiresPermission(code = "evaluation.read_exam_boards")
    public ResponseEntity<byte[]> download(@PathVariable Long id, @RequestParam(defaultValue = "pdf") String format) {
        ExamBoardActaFile acta = generateActaUseCase.generate(new GenerateExamBoardActaCommand(id, ExportFormat.parse(format)));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(acta.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(acta.fileName()).build().toString())
                .body(acta.content());
    }
}
