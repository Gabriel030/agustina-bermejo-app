package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationSummaryResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardTribunalMemberResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoardTribunalRole;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.export.ExportFileWriter;
import com.red_escuela.backend.shared.export.ExportFormat;
import com.red_escuela.backend.shared.export.ExportFrame;
import com.red_escuela.backend.shared.export.ExportFrameProvider;
import com.red_escuela.backend.shared.export.ExportSigner;
import com.red_escuela.backend.shared.export.ExportTable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class ExamBoardActaWorkbookWriter {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.forLanguageTag("es-AR"));
    private static final List<String> HEADERS = List.of("N.°", "Apellido y nombre", "DNI", "Condición", "Escrita", "Oral", "Final");
    private static final String PRESIDENT_ROLE = "Presidente";
    private static final String MEMBER_ROLE = "Vocal";

    private final ExportFileWriter fileWriter;
    private final ExportFrameProvider frameProvider;

    public ExamBoardActaWorkbookWriter(ExportFileWriter fileWriter, ExportFrameProvider frameProvider) {
        this.fileWriter = fileWriter;
        this.frameProvider = frameProvider;
    }

    public byte[] write(ExamBoardResponse board, List<ExamBoardRegistrationSummaryResponse> registrants) {
        ExportFrame frame = frameProvider.frameWith(filtersOf(board), signersOf(board));
        ExportTable table = new ExportTable("Acta de mesa", HEADERS, rowsOf(registrants), frame);
        return fileWriter.write(table, ExportFormat.XLSX);
    }

    private String filtersOf(ExamBoardResponse board) {
        String subject = board.subjectName() != null ? board.subjectName() : board.courseSubjectName();
        return "Materia: " + dashIfBlank(subject) + " · Fecha y hora: " + board.examDate().format(DATE_TIME)
                + " · Libro: " + dashIfBlank(board.bookNumber()) + " · Folio: " + dashIfBlank(board.folioNumber());
    }

    private List<ExportSigner> signersOf(ExamBoardResponse board) {
        return board.tribunalMembers().stream()
                .map(this::signerOf)
                .toList();
    }

    private ExportSigner signerOf(ExamBoardTribunalMemberResponse member) {
        String role = member.role() == ExamBoardTribunalRole.PRESIDENT ? PRESIDENT_ROLE : MEMBER_ROLE;
        return new ExportSigner(member.name(), role, null);
    }

    private List<List<String>> rowsOf(List<ExamBoardRegistrationSummaryResponse> registrants) {
        List<List<String>> rows = new ArrayList<>();
        int number = 1;
        for (ExamBoardRegistrationSummaryResponse registrant : registrants) {
            rows.add(rowOf(number++, registrant));
        }
        return rows;
    }

    private List<String> rowOf(int number, ExamBoardRegistrationSummaryResponse registrant) {
        return List.of(String.valueOf(number), dashIfBlank(registrant.studentName()), dashIfBlank(registrant.dni()),
                conditionOf(registrant), scoreText(registrant.writtenScore()), scoreText(registrant.oralScore()),
                scoreText(registrant.finalScore()));
    }

    private String conditionOf(ExamBoardRegistrationSummaryResponse registrant) {
        if (registrant.result() != null) {
            return switch (registrant.result()) {
                case PASSED -> "Aprobado";
                case FAILED -> "Desaprobado";
                case ABSENT -> "Ausente";
            };
        }
        if (registrant.pendingFinalScore() != null) {
            return "Pendiente de autorizar";
        }
        return switch (registrant.status()) {
            case "ABSENT" -> "Ausente";
            case "WITHDRAWN" -> "Baja";
            default -> "Inscripto";
        };
    }

    private String scoreText(Grade score) {
        return score == null ? "-" : score.value().toPlainString();
    }

    private String scoreText(BigDecimal score) {
        return score == null ? "-" : score.toPlainString();
    }

    private String dashIfBlank(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
