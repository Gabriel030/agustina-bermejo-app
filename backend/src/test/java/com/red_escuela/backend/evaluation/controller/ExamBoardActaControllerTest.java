package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.evaluation.dto.ExamBoardActaFile;
import com.red_escuela.backend.evaluation.exception.ExamBoardCanceledException;
import com.red_escuela.backend.evaluation.exception.NotExamBoardTribunalMemberException;
import com.red_escuela.backend.evaluation.usecase.examboard.GenerateExamBoardActaCommand;
import com.red_escuela.backend.evaluation.usecase.examboard.GenerateExamBoardActaUseCase;
import com.red_escuela.backend.shared.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ExamBoardActaControllerTest {

    private GenerateExamBoardActaUseCase useCase;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        useCase = mock(GenerateExamBoardActaUseCase.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new ExamBoardActaController(useCase))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void givenUseCaseReturnsActa_whenDownload_thenPdfIsServed() throws Exception {
        when(useCase.generate(new GenerateExamBoardActaCommand(5L, ExportFormat.PDF))).thenReturn(new ExamBoardActaFile("acta-mesa-5.pdf", new byte[] {1, 2, 3}, "application/pdf"));

        mockMvc.perform(get("/exam-boards/5/acta"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("acta-mesa-5.pdf")))
                .andExpect(content().bytes(new byte[] {1, 2, 3}));
    }

    @Test
    void givenUseCaseRejectsNonTribunalMember_whenDownload_thenNotFound() throws Exception {
        when(useCase.generate(new GenerateExamBoardActaCommand(5L, ExportFormat.PDF))).thenThrow(new NotExamBoardTribunalMemberException(9L, 5L));

        mockMvc.perform(get("/exam-boards/5/acta")).andExpect(status().isNotFound());
    }

    @Test
    void givenCanceledBoard_whenDownload_thenConflictByCode() throws Exception {
        when(useCase.generate(new GenerateExamBoardActaCommand(5L, ExportFormat.PDF))).thenThrow(new ExamBoardCanceledException(5L));

        mockMvc.perform(get("/exam-boards/5/acta"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EXAM_BOARD_CANCELED"));
    }
    @Test
    void givenXlsxFormat_whenDownload_thenSpreadsheetIsServedWithItsOwnContentType() throws Exception {
        String xlsx = ExportFormat.XLSX.contentType();
        when(useCase.generate(new GenerateExamBoardActaCommand(5L, ExportFormat.XLSX)))
                .thenReturn(new ExamBoardActaFile("acta-mesa-5.xlsx", new byte[] {4}, xlsx));

        mockMvc.perform(get("/exam-boards/5/acta").param("format", "xlsx"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(xlsx))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("acta-mesa-5.xlsx")));
    }

    @Test
    void givenUnknownFormat_whenDownload_thenBadRequest() throws Exception {
        mockMvc.perform(get("/exam-boards/5/acta").param("format", "docx")).andExpect(status().isBadRequest());
    }
}
