package com.red_escuela.backend.characterization.coursework;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.attendance.dto.AttendanceEntry;
import com.red_escuela.backend.attendance.dto.CargarAsistenciaRequest;
import com.red_escuela.backend.attendance.dto.UpdateClassSessionNotesRequest;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Percentage;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ClassBookHttpTest extends CourseworkCharacterizationSupport {

    private static final LocalDate FIRST_DAY = LocalDate.of(2026, 3, 2);
    private static final LocalDate SECOND_DAY = LocalDate.of(2026, 3, 9);
    private static final LocalDate THIRD_DAY = LocalDate.of(2026, 3, 16);
    private static final String REASON = "El tema cargado era de otra clase";

    private Classroom classroom(String key, String dniBase) {
        return persistClassroom(key, dniBase, persistScheme(2, true, null),
                Percentage.ofPoints(new BigDecimal("25")), 10, 10, InstructorRole.LEAD);
    }

    private void loadClass(Classroom classroom, LocalDate day, String topic, String observations) throws Exception {
        postJson(classroom.teacher(), "/program-sections/" + classroom.section().getId() + "/attendance",
                new CargarAsistenciaRequest(day,
                        List.of(new AttendanceEntry(classroom.enrollment().getId(), AttendanceStatus.PRESENT)),
                        topic, observations))
                .andExpect(status().isCreated());
    }

    private String bookPath(Classroom classroom) {
        return "/program-sections/" + classroom.section().getId() + "/class-book";
    }

    private String sessionPath(Classroom classroom, LocalDate day) {
        return "/program-sections/" + classroom.section().getId() + "/class-sessions/" + day;
    }

    private ResultActions patchNotes(Person actor, String path, UpdateClassSessionNotesRequest body) throws Exception {
        return mockMvc.perform(patch(path)
                .header(HttpHeaders.AUTHORIZATION, bearer(actor))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private String revisionsPath(Classroom classroom, LocalDate day) {
        return sessionPath(classroom, day) + "/revisions";
    }

    private byte[] download(Person actor, String path) throws Exception {
        return mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, bearer(actor)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
    }

    @Test
    void teacherListsOwnClassBookInChronologicalOrderWithTopicAndObservations() throws Exception {
        Classroom classroom = classroom("cb1", "7700001");
        loadClass(classroom, SECOND_DAY, "Derivadas", "Trajeron la calculadora");
        loadClass(classroom, FIRST_DAY, "Limites", null);

        getAs(classroom.teacher(), bookPath(classroom))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].classDate").value("2026-03-02"))
                .andExpect(jsonPath("$.items[0].topic").value("Limites"))
                .andExpect(jsonPath("$.items[0].status").value("HELD"))
                .andExpect(jsonPath("$.items[0].instructorName").value(classroom.teacher().getName() + " " + classroom.teacher().getLastname()))
                .andExpect(jsonPath("$.items[1].classDate").value("2026-03-09"))
                .andExpect(jsonPath("$.items[1].observations").value("Trajeron la calculadora"));
    }

    @Test
    void classBookIsPaginatedKeepingChronologicalOrder() throws Exception {
        Classroom classroom = classroom("cb2", "7700002");
        loadClass(classroom, FIRST_DAY, "Uno", null);
        loadClass(classroom, SECOND_DAY, "Dos", null);
        loadClass(classroom, THIRD_DAY, "Tres", null);

        getAs(classroom.teacher(), bookPath(classroom) + "?page=1&size=2")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].topic").value("Tres"));
    }

    @Test
    void classWithoutTopicAndCanceledClassAreFlagged() throws Exception {
        Classroom classroom = classroom("cb3", "7700003");
        loadClass(classroom, FIRST_DAY, null, null);
        postEmpty(classroom.teacher(), sessionPath(classroom, SECOND_DAY) + "/cancel").andExpect(status().isOk());

        getAs(classroom.teacher(), bookPath(classroom))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].withoutTopic").value(true))
                .andExpect(jsonPath("$.items[0].canceled").value(false))
                .andExpect(jsonPath("$.items[1].canceled").value(true))
                .andExpect(jsonPath("$.items[1].status").value("CANCELED"));
    }

    @Test
    void directorAndPreceptorListTheClassBookButStudentsAndOtherTeachersCannot() throws Exception {
        Classroom classroom = classroom("cb4", "7700004");
        Classroom other = classroom("cb4b", "7700005");
        Person director = persistPerson("cb4.director", "77000047", "DIRECTOR");
        Person preceptor = persistPerson("cb4.preceptor", "77000048", "PRECEPTOR");
        loadClass(classroom, FIRST_DAY, "Tema", null);

        getAs(director, bookPath(classroom)).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        getAs(preceptor, bookPath(classroom)).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        getAs(other.teacher(), bookPath(classroom)).andExpect(status().isNotFound());
        getAs(classroom.student(), bookPath(classroom)).andExpect(status().isForbidden());
    }

    @Test
    void classBookOfAMissingSectionIsNotFound() throws Exception {
        Classroom classroom = classroom("cb5", "7700006");
        Person director = persistPerson("cb5.director", "77000067", "DIRECTOR");

        getAs(director, "/program-sections/" + (classroom.section().getId() + 1_000_000) + "/class-book")
                .andExpect(status().isNotFound());
    }

    @Test
    void teacherEditsTopicAndObservationsAndTheRevisionKeepsWhoWhenAndPreviousValue() throws Exception {
        Classroom classroom = classroom("cb6", "7700007");
        loadClass(classroom, FIRST_DAY, "Tema original", "Obs original");

        patchNotes(classroom.teacher(), sessionPath(classroom, FIRST_DAY),
                new UpdateClassSessionNotesRequest("Tema corregido", "Obs corregida", REASON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topic").value("Tema corregido"))
                .andExpect(jsonPath("$.observations").value("Obs corregida"));

        getAs(classroom.teacher(), bookPath(classroom))
                .andExpect(jsonPath("$.items[0].topic").value("Tema corregido"));
        assertThat(countRows("ClassSessionRevision", "e.previousTopic = 'Tema original' and e.newTopic = 'Tema corregido'"
                + " and e.previousObservations = 'Obs original' and e.newObservations = 'Obs corregida'"
                + " and e.editedBy.id = " + classroom.instructor().getId() + " and e.editedAt is not null"))
                .isEqualTo(1);
    }

    @Test
    void editingWithTheSameValuesOrOnlyOneFieldDoesNotCreateNoiseInTheRevisions() throws Exception {
        Classroom classroom = classroom("cb7", "7700008");
        loadClass(classroom, FIRST_DAY, "Tema", "Obs");

        patchNotes(classroom.teacher(), sessionPath(classroom, FIRST_DAY), new UpdateClassSessionNotesRequest("Tema", "Obs", null))
                .andExpect(status().isOk());
        assertThat(countRows("ClassSessionRevision", "e.classSession.subjectSection.id = " + classroom.section().getId())).isZero();

        patchNotes(classroom.teacher(), sessionPath(classroom, FIRST_DAY), new UpdateClassSessionNotesRequest("Tema 2", null, REASON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topic").value("Tema 2"))
                .andExpect(jsonPath("$.observations").value("Obs"));
        assertThat(countRows("ClassSessionRevision", "e.classSession.subjectSection.id = " + classroom.section().getId())).isEqualTo(1);
    }

    @Test
    void blankTopicClearsItAndTheClassBookMarksItWithoutTopic() throws Exception {
        Classroom classroom = classroom("cb8", "7700009");
        loadClass(classroom, FIRST_DAY, "Tema", null);

        patchNotes(classroom.teacher(), sessionPath(classroom, FIRST_DAY), new UpdateClassSessionNotesRequest("   ", null, REASON))
                .andExpect(status().isOk());

        getAs(classroom.teacher(), bookPath(classroom))
                .andExpect(jsonPath("$.items[0].withoutTopic").value(true));
    }

    @Test
    void notesOverTheLimitAreRejectedWithUnprocessableEntityAndExactLimitsAreAccepted() throws Exception {
        Classroom classroom = classroom("cb9", "7700010");
        loadClass(classroom, FIRST_DAY, "Tema", null);
        String path = sessionPath(classroom, FIRST_DAY);

        patchNotes(classroom.teacher(), path, new UpdateClassSessionNotesRequest("t".repeat(1001), null, REASON))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CLASS_SESSION_TOPIC_TOO_LONG"));
        patchNotes(classroom.teacher(), path, new UpdateClassSessionNotesRequest(null, "o".repeat(501), REASON))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("CLASS_SESSION_OBSERVATIONS_TOO_LONG"));
        patchNotes(classroom.teacher(), path, new UpdateClassSessionNotesRequest("t".repeat(1000), "o".repeat(500), REASON))
                .andExpect(status().isOk());

        assertThat(countRows("ClassSessionRevision", "e.classSession.subjectSection.id = " + classroom.section().getId())).isEqualTo(1);
    }

    @Test
    void onlyTheTeacherOfTheSectionEditsNotesAndMissingOrCanceledClassesAreRejected() throws Exception {
        Classroom classroom = classroom("cb10", "7700011");
        Classroom other = classroom("cb10b", "7700012");
        Person preceptor = persistPerson("cb10.preceptor", "77000117", "PRECEPTOR");
        loadClass(classroom, FIRST_DAY, "Tema", null);
        postEmpty(classroom.teacher(), sessionPath(classroom, SECOND_DAY) + "/cancel").andExpect(status().isOk());
        UpdateClassSessionNotesRequest body = new UpdateClassSessionNotesRequest("Cambio", null, REASON);

        patchNotes(other.teacher(), sessionPath(classroom, FIRST_DAY), body).andExpect(status().isNotFound());
        patchNotes(preceptor, sessionPath(classroom, FIRST_DAY), body).andExpect(status().isForbidden());
        patchNotes(classroom.student(), sessionPath(classroom, FIRST_DAY), body).andExpect(status().isForbidden());
        patchNotes(classroom.teacher(), sessionPath(classroom, THIRD_DAY), body).andExpect(status().isNotFound());
        patchNotes(classroom.teacher(), sessionPath(classroom, SECOND_DAY), body)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLASS_SESSION_CANCELED"));

        getAs(classroom.teacher(), bookPath(classroom)).andExpect(jsonPath("$.items[0].topic").value("Tema"));
    }

    @Test
    void xlsxExportHasHeaderTopicColumnAndSignatureSpace() throws Exception {
        Classroom classroom = classroom("cb11", "7700013");
        loadClass(classroom, FIRST_DAY, "Limites y continuidad", "Sin novedades");
        postEmpty(classroom.teacher(), sessionPath(classroom, SECOND_DAY) + "/cancel").andExpect(status().isOk());

        byte[] file = download(classroom.teacher(), bookPath(classroom) + "/export?format=xlsx");

        List<String> cells = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file))) {
            Sheet sheet = workbook.getSheetAt(0);
            for (Row row : sheet) {
                row.forEach(cell -> cells.add(formatter.formatCellValue(cell)));
            }
        }
        assertThat(cells).contains("Libro de temas", "Comisión: Comision cb11", "Materia: Materia cb11", "Tema", "Observaciones",
                "Limites y continuidad", "Sin novedades", "Clase cancelada", "2026-03-02", "2026-03-09");
        assertThat(cells).anyMatch(value -> value.startsWith("Firma del docente"));
        assertThat(cells).anyMatch(value -> value.startsWith("Firma de Dirección"));
        assertThat(cells).anyMatch(value -> value.startsWith("Docentes: " + classroom.teacher().getName()));
    }

    @Test
    void pdfExportOpensWithHeaderTopicAndSignatureSpace() throws Exception {
        Classroom classroom = classroom("cb12", "7700014");
        Person director = persistPerson("cb12.director", "77000147", "DIRECTOR");
        loadClass(classroom, FIRST_DAY, "Integrales definidas con ñandú y acentos áéíóú", null);

        byte[] file = download(director, bookPath(classroom) + "/export?format=pdf");

        try (PDDocument document = Loader.loadPDF(file)) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("Libro de temas", "Comisión: Comision cb12", "Materia: Materia cb12",
                    "Integrales definidas con ñandú y acentos áéíóú", "Firma del docente", "Firma de Dirección", "2026-03-02");
        }
    }

    @Test
    void pdfExportSurvivesTopicsWithUnsupportedCharactersAndVeryLongTopicsOverManyPages() throws Exception {
        Classroom classroom = classroom("cb13", "7700015");
        loadClass(classroom, FIRST_DAY, "Tema con emoji 😀 y salto\nde linea " + "palabra ".repeat(120), "x".repeat(300));
        LocalDate day = SECOND_DAY;
        for (int i = 0; i < 10; i++) {
            loadClass(classroom, day, "Tema numero " + i + " " + "contenido ".repeat(90), null);
            day = day.plusDays(7);
        }

        byte[] file = download(classroom.teacher(), bookPath(classroom) + "/export?format=pdf");

        try (PDDocument document = Loader.loadPDF(file)) {
            assertThat(document.getNumberOfPages()).isGreaterThan(1);
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("Tema numero 9", "Firma del docente");
        }
    }

    @Test
    void exportIsDeniedToAnotherTeacherAndUnknownFormatFallsBackToPdf() throws Exception {
        Classroom classroom = classroom("cb14", "7700016");
        Classroom other = classroom("cb14b", "7700017");
        loadClass(classroom, FIRST_DAY, "Tema", null);

        mockMvc.perform(get(bookPath(classroom) + "/export?format=xlsx").header(HttpHeaders.AUTHORIZATION, bearer(other.teacher())))
                .andExpect(status().isNotFound());
        byte[] fallback = download(classroom.teacher(), bookPath(classroom) + "/export?format=csv");
        assertThat(new String(fallback, 0, 4)).isEqualTo("%PDF");
    }
    @Test
    void correctionWithoutReasonIsRejectedAsBadRequestAndKeepsTheTopic() throws Exception {
        Classroom classroom = classroom("cb15", "7700018");
        loadClass(classroom, FIRST_DAY, "Tema", null);
        String path = sessionPath(classroom, FIRST_DAY);

        patchNotes(classroom.teacher(), path, new UpdateClassSessionNotesRequest("Otro tema", null, null))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CLASS_SESSION_CORRECTION_REASON_REQUIRED"));
        patchNotes(classroom.teacher(), path, new UpdateClassSessionNotesRequest(null, "Nueva obs", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CLASS_SESSION_CORRECTION_REASON_REQUIRED"));

        getAs(classroom.teacher(), bookPath(classroom))
                .andExpect(jsonPath("$.items[0].topic").value("Tema"));
        assertThat(countRows("ClassSessionRevision", "e.classSession.subjectSection.id = " + classroom.section().getId())).isZero();
    }

    @Test
    void correctionReasonShorterThanTenOrLongerThanFiveHundredCharactersIsRejectedAndTheBoundsAreAccepted() throws Exception {
        Classroom classroom = classroom("cb16", "7700019");
        loadClass(classroom, FIRST_DAY, "Tema", null);
        String path = sessionPath(classroom, FIRST_DAY);

        patchNotes(classroom.teacher(), path, new UpdateClassSessionNotesRequest("Otro tema", null, "  " + "m".repeat(9) + "  "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CLASS_SESSION_CORRECTION_REASON_INVALID"));
        patchNotes(classroom.teacher(), path, new UpdateClassSessionNotesRequest("Otro tema", null, "m".repeat(501)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CLASS_SESSION_CORRECTION_REASON_INVALID"));
        patchNotes(classroom.teacher(), path, new UpdateClassSessionNotesRequest("Otro tema", null, "  " + "m".repeat(10) + "  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topic").value("Otro tema"));
        patchNotes(classroom.teacher(), path, new UpdateClassSessionNotesRequest("Tercer tema", null, "m".repeat(500)))
                .andExpect(status().isOk());

        assertThat(countRows("ClassSessionRevision", "e.classSession.subjectSection.id = " + classroom.section().getId()
                + " and e.reason = '" + "m".repeat(10) + "'")).isEqualTo(1);
    }

    @Test
    void firstTopicIsLoadedWithoutReasonAndIsNotListedAsACorrection() throws Exception {
        Classroom classroom = classroom("cb17", "7700020");
        loadClass(classroom, FIRST_DAY, null, null);

        patchNotes(classroom.teacher(), sessionPath(classroom, FIRST_DAY), new UpdateClassSessionNotesRequest("Primer tema", null, null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.topic").value("Primer tema"));

        getAs(classroom.teacher(), revisionsPath(classroom, FIRST_DAY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void classWithoutCorrectionsHasAnEmptyHistory() throws Exception {
        Classroom classroom = classroom("cb18", "7700021");
        loadClass(classroom, FIRST_DAY, "Tema", "Obs");

        getAs(classroom.teacher(), revisionsPath(classroom, FIRST_DAY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void correctionsWithReasonAreListedMostRecentFirstWithAuthorAndPreviousValues() throws Exception {
        Classroom classroom = classroom("cb19", "7700022");
        loadClass(classroom, FIRST_DAY, "Tema original", "Obs original");
        String path = sessionPath(classroom, FIRST_DAY);
        patchNotes(classroom.teacher(), path, new UpdateClassSessionNotesRequest("Tema corregido", null, "  " + REASON + "  "))
                .andExpect(status().isOk());
        patchNotes(classroom.teacher(), path, new UpdateClassSessionNotesRequest(null, "Obs corregida", "Faltaba aclarar la tarea"))
                .andExpect(status().isOk());

        getAs(classroom.teacher(), revisionsPath(classroom, FIRST_DAY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].reason").value("Faltaba aclarar la tarea"))
                .andExpect(jsonPath("$[0].previousTopic").value("Tema corregido"))
                .andExpect(jsonPath("$[0].newTopic").value("Tema corregido"))
                .andExpect(jsonPath("$[0].previousObservations").value("Obs original"))
                .andExpect(jsonPath("$[0].newObservations").value("Obs corregida"))
                .andExpect(jsonPath("$[0].author").value(classroom.teacher().getName() + " " + classroom.teacher().getLastname()))
                .andExpect(jsonPath("$[0].editedAt").isNotEmpty())
                .andExpect(jsonPath("$[1].reason").value(REASON))
                .andExpect(jsonPath("$[1].previousTopic").value("Tema original"))
                .andExpect(jsonPath("$[1].newTopic").value("Tema corregido"))
                .andExpect(jsonPath("$[1].previousObservations").value("Obs original"))
                .andExpect(jsonPath("$[1].newObservations").value("Obs original"));
    }

    @Test
    void historyIsReadableByStaffButNotByStudentsOrOtherTeachersAndAMissingClassIsNotFound() throws Exception {
        Classroom classroom = classroom("cb20", "7700023");
        Classroom other = classroom("cb20b", "7700024");
        Person director = persistPerson("cb20.director", "77000237", "DIRECTOR");
        Person preceptor = persistPerson("cb20.preceptor", "77000238", "PRECEPTOR");
        loadClass(classroom, FIRST_DAY, "Tema", null);
        patchNotes(classroom.teacher(), sessionPath(classroom, FIRST_DAY), new UpdateClassSessionNotesRequest("Tema nuevo", null, REASON))
                .andExpect(status().isOk());

        getAs(director, revisionsPath(classroom, FIRST_DAY)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        getAs(preceptor, revisionsPath(classroom, FIRST_DAY)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        getAs(other.teacher(), revisionsPath(classroom, FIRST_DAY)).andExpect(status().isNotFound());
        getAs(classroom.student(), revisionsPath(classroom, FIRST_DAY)).andExpect(status().isForbidden());
        getAs(classroom.teacher(), revisionsPath(classroom, SECOND_DAY)).andExpect(status().isNotFound());
    }
}
