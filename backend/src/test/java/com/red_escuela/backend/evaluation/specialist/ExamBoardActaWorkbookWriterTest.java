package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.dto.InstructorSummaryResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationSummaryResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardTribunalMemberResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoardFinalResult;
import com.red_escuela.backend.evaluation.entity.ExamBoardTribunalRole;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.export.ExportFileWriter;
import com.red_escuela.backend.shared.export.ExportFrame;
import com.red_escuela.backend.shared.export.ExportFrameProvider;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExamBoardActaWorkbookWriterTest {

    private final ExportFrameProvider frameProvider = (filters, signers) ->
            new ExportFrame("Instituto Demo", null, filters, "25/12/2026 10:00", signers);
    private final ExamBoardActaWorkbookWriter writer = new ExamBoardActaWorkbookWriter(new ExportFileWriter(), frameProvider);

    private ExamBoardResponse board() {
        return new ExamBoardResponse(5L, 1L, "Programación II", null, null, 2L, LocalDateTime.of(2027, 2, 15, 9, 0),
                null, null, "Aula 3", "CLOSED", List.of(7L, 8L),
                List.of(new InstructorSummaryResponse(7L, "Marcela Suárez"), new InstructorSummaryResponse(8L, "Pablo Ledesma")),
                null, null, null, null, null, "12", "87", 7L,
                List.of(new ExamBoardTribunalMemberResponse(7L, "Marcela Suárez", ExamBoardTribunalRole.PRESIDENT),
                        new ExamBoardTribunalMemberResponse(8L, "Pablo Ledesma", ExamBoardTribunalRole.MEMBER)));
    }

    private ExamBoardRegistrationSummaryResponse graded() {
        return new ExamBoardRegistrationSummaryResponse(1L, "Ortega, Julián", "30111222", "Carrera", 1, "GRADED",
                new BigDecimal("7.00"), 1L, null, null, null, null, ExamBoardFinalResult.PASSED, null, null,
                Grade.of(new BigDecimal("6.50")), Grade.of(new BigDecimal("7.50")), null, null);
    }

    private List<String> cellsOf(byte[] content) throws IOException {
        List<String> cells = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            Sheet sheet = workbook.getSheetAt(0);
            for (Row row : sheet) {
                row.forEach(cell -> cells.add(formatter.formatCellValue(cell)));
            }
        }
        return cells;
    }

    @Test
    void workbookCarriesTheFrameTheTribunalAsSignersAndEachScoreColumn() throws IOException {
        List<String> cells = cellsOf(writer.write(board(), List.of(graded())));

        assertThat(cells).contains("Instituto Demo", "Ortega, Julián", "30111222", "Aprobado", "6.50", "7.50", "7.00",
                "Marcela Suárez", "Presidente", "Pablo Ledesma", "Vocal");
        assertThat(String.join("|", cells)).contains("Programación II").contains("Libro: 12").contains("Folio: 87");
    }

    @Test
    void aFinalScoreWaitingForAuthorizationShowsAsPendingInTheCondition() throws IOException {
        ExamBoardRegistrationSummaryResponse pending = new ExamBoardRegistrationSummaryResponse(1L, "Ortega, Julián", "30111222",
                "Carrera", 1, "REGISTERED", null, 1L, null, null, null, null, null, null, null,
                null, null, Grade.of(new BigDecimal("7")), 9L);

        List<String> cells = cellsOf(writer.write(board(), List.of(pending)));

        assertThat(cells).contains("Pendiente de autorizar");
    }
}
