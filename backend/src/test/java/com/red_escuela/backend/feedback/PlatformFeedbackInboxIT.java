package com.red_escuela.backend.feedback;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.storage.FileStorageService;
import com.red_escuela.backend.shared.storage.StoredFeedbackImage;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.platform.panel.enabled=true")
class PlatformFeedbackInboxIT extends AbstractIntegrationTest {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final String REPORTER_NAME = "Rosario Quispe";
    private static final String REPORTER_EMAIL = "rosario.quispe@example.org";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtService jwtService;
    @Autowired private TransactionTemplate transactions;
    @Autowired private EntityManager entityManager;
    @Autowired private RoleRepository roleRepository;
    @Autowired private FileStorageService fileStorageService;
    @Autowired private MeterRegistry meterRegistry;

    private Long adminId;
    private String adminToken;
    private Long northId;
    private Long southId;

    @BeforeEach
    void registerInstitutesAndAnAdmin() {
        Person admin = transactions.execute(status -> persistPerson("PLATFORM_ADMIN", "Paula", "Plataforma"));
        adminId = admin.getId();
        adminToken = jwtService.generateAccessToken(admin);
        northId = insertInstitute("Instituto Norte", "PROD");
        southId = insertInstitute("Instituto Sur", "DEV");
    }

    @AfterEach
    void clearState() {
        jdbc.update("delete from platform_feedback_note");
        jdbc.update("delete from platform_feedback_attachment");
        jdbc.update("delete from platform_feedback");
        jdbc.update("delete from platform_instance_health_event");
        jdbc.update("delete from platform_instance_health");
        jdbc.update("delete from platform_institute");
        jdbc.update("delete from audit_log where entity_type = 'PLATFORM_FEEDBACK'");
    }

    @Test
    void listFeedbackFiltersByScreenInstituteEnvironmentRoleAndDateRange() throws Exception {
        UUID teacherNotes = insertFeedback(northId, "docente", "/docente/notas", "Notas", "No carga la nota", "NEW", "2026-12-10T15:00:00Z");
        UUID studentGeneral = insertFeedback(northId, "alumno", null, null, "Quiero otro color", "NEW", "2026-12-12T15:00:00Z");
        UUID southTeacherNotes = insertFeedback(southId, "docente", "/docente/notas", "Notas", "Se cuelga al guardar", "NEW", "2026-12-15T15:00:00Z");
        UUID southAttendance = insertFeedback(southId, "preceptor", "/preceptor/asistencia", "Asistencia", "Falta un botón", "NEW", "2026-12-20T15:00:00Z");

        assertThat(idsOf(list(""))).containsExactly(southAttendance, southTeacherNotes, studentGeneral, teacherNotes);
        assertThat(idsOf(list("screenPattern=/docente/notas"))).containsExactly(southTeacherNotes, teacherNotes);
        assertThat(idsOf(list("instituteId=" + northId))).containsExactly(studentGeneral, teacherNotes);
        assertThat(idsOf(list("environment=DEV"))).containsExactly(southAttendance, southTeacherNotes);
        assertThat(idsOf(list("environment=prod"))).containsExactly(studentGeneral, teacherNotes);
        assertThat(idsOf(list("role=docente"))).containsExactly(southTeacherNotes, teacherNotes);
        assertThat(idsOf(list("from=2026-12-12&to=2026-12-15"))).containsExactly(southTeacherNotes, studentGeneral);
        assertThat(idsOf(list("from=2026-12-20"))).containsExactly(southAttendance);
        assertThat(idsOf(list("to=2026-12-10"))).containsExactly(teacherNotes);
        assertThat(idsOf(list("environment=DEV&role=docente&from=2026-12-01&to=2026-12-31"))).containsExactly(southTeacherNotes);
        assertThat(idsOf(list("q=COLOR"))).containsExactly(studentGeneral);
        assertThat(idsOf(list("sort=title,asc"))).containsExactly(southAttendance, teacherNotes, studentGeneral, southTeacherNotes);
    }

    @Test
    void listFeedbackReturnsItemsWithInstituteNameEnvironmentAndNoReporterContact() throws Exception {
        UUID id = insertFeedback(southId, "docente", "/docente/notas", "Notas", "No carga la nota", "NEW", "2026-12-10T15:00:00Z");

        MvcResult result = mockMvc.perform(adminGet("/platform/feedback"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(id.toString()))
                .andExpect(jsonPath("$.items[0].instituteName").value("Instituto Sur"))
                .andExpect(jsonPath("$.items[0].environment").value("DEV"))
                .andExpect(jsonPath("$.items[0].screenName").value("Notas"))
                .andExpect(jsonPath("$.items[0].status").value("NEW"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.totalCount").value(1))
                .andReturn();

        assertThat(result.getResponse().getContentAsString()).doesNotContain(REPORTER_EMAIL, REPORTER_NAME, "Detalle suficiente");
    }

    @Test
    void listFeedbackReturnsFacetsForTheFilterControls() throws Exception {
        insertFeedback(northId, "docente", "/docente/notas", "Notas", "Uno", "NEW", "2026-12-10T15:00:00Z");
        insertFeedback(southId, "preceptor", "/preceptor/asistencia", "Asistencia", "Dos", "NEW", "2026-12-11T15:00:00Z");
        insertFeedback(southId, "alumno", null, null, "Tres", "NEW", "2026-12-12T15:00:00Z");

        mockMvc.perform(adminGet("/platform/feedback"))
                .andExpect(jsonPath("$.facets.screen.length()").value(2))
                .andExpect(jsonPath("$.facets.screen[0].name").value("Asistencia"))
                .andExpect(jsonPath("$.facets.screen[0].pattern").value("/preceptor/asistencia"))
                .andExpect(jsonPath("$.facets.institute.length()").value(2))
                .andExpect(jsonPath("$.facets.institute[0].name").value("Instituto Norte"))
                .andExpect(jsonPath("$.facets.environment[0]").value("DEV"))
                .andExpect(jsonPath("$.facets.environment[1]").value("PROD"))
                .andExpect(jsonPath("$.facets.role[0]").value("alumno"))
                .andExpect(jsonPath("$.facets.role.length()").value(3));
    }

    @Test
    void listFeedbackPaginatesAndRejectsAnUnknownSort() throws Exception {
        for (int index = 1; index <= 5; index++) {
            insertFeedback(northId, "docente", null, null, "Titulo " + index, "NEW", "2026-12-0" + index + "T15:00:00Z");
        }

        mockMvc.perform(adminGet("/platform/feedback?size=2&page=1"))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].title").value("Titulo 3"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.totalCount").value(5));
        mockMvc.perform(adminGet("/platform/feedback?sort=reporterEmail,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PLATFORM_FEEDBACK_REQUEST_INVALID"));
    }

    @Test
    void listFeedbackSearchTreatsWildcardsAsLiteralText() throws Exception {
        UUID percent = insertFeedback(northId, "docente", null, null, "Descuento del 50% mal", "NEW", "2026-12-10T15:00:00Z");
        insertFeedback(northId, "docente", null, null, "Descuento del 500 mal", "NEW", "2026-12-11T15:00:00Z");

        MvcResult found = mockMvc.perform(adminGet("/platform/feedback").param("q", "50%")).andExpect(status().isOk()).andReturn();

        assertThat(idsOf(found)).containsExactly(percent);
    }

    @Test
    void listFeedbackReturnsCountsPerStatusIgnoringStatusFilter() throws Exception {
        insertFeedback(northId, "docente", null, null, "A", "NEW", "2026-12-10T15:00:00Z");
        insertFeedback(northId, "docente", null, null, "B", "NEW", "2026-12-11T15:00:00Z");
        UUID seen = insertFeedback(northId, "docente", null, null, "C", "SEEN", "2026-12-12T15:00:00Z");
        insertFeedback(northId, "alumno", null, null, "D", "RESOLVED", "2026-12-13T15:00:00Z");
        insertFeedback(southId, "docente", null, null, "E", "NEW", "2026-12-14T15:00:00Z");

        mockMvc.perform(adminGet("/platform/feedback?status=SEEN&instituteId=" + northId))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(seen.toString()))
                .andExpect(jsonPath("$.totalCount").value(1))
                .andExpect(jsonPath("$.counts.NEW").value(2))
                .andExpect(jsonPath("$.counts.SEEN").value(1))
                .andExpect(jsonPath("$.counts.RESOLVED").value(1));
        mockMvc.perform(adminGet("/platform/feedback?role=docente"))
                .andExpect(jsonPath("$.counts.NEW").value(3))
                .andExpect(jsonPath("$.counts.SEEN").value(1))
                .andExpect(jsonPath("$.counts.RESOLVED").value(0));
    }

    @Test
    void openingDetailMovesNewToSeenOnlyOnce() throws Exception {
        UUID id = insertFeedback(northId, "docente", "/docente/notas", "Notas", "No carga la nota", "NEW", "2026-12-10T15:00:00Z");

        mockMvc.perform(adminGet("/platform/feedback/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SEEN"))
                .andExpect(jsonPath("$.statusChangedAt").isNotEmpty())
                .andExpect(jsonPath("$.reporterName").value(REPORTER_NAME))
                .andExpect(jsonPath("$.reporterEmail").value(REPORTER_EMAIL))
                .andExpect(jsonPath("$.instituteName").value("Instituto Norte"))
                .andExpect(jsonPath("$.environment").value("PROD"))
                .andExpect(jsonPath("$.clientContext.browser").value("Chrome"))
                .andExpect(jsonPath("$.recentErrors[0].status").value(500))
                .andExpect(jsonPath("$.screenPattern").value("/docente/notas"));
        Instant firstChange = statusChangedAtOf(id);
        mockMvc.perform(adminGet("/platform/feedback/" + id)).andExpect(jsonPath("$.status").value("SEEN"));
        assertThat(statusChangedAtOf(id)).isEqualTo(firstChange);
        assertThat(auditCount("PLATFORM_FEEDBACK_STATUS_CHANGED")).isEqualTo(1);

        mockMvc.perform(adminPut("/platform/feedback/" + id + "/status", "{\"status\":\"NEW\"}")).andExpect(status().isOk());
        mockMvc.perform(adminGet("/platform/feedback/" + id)).andExpect(jsonPath("$.status").value("NEW"));
        assertThat(statusOf(id)).isEqualTo("NEW");
    }

    @Test
    void detailOfAnUnknownFeedbackIsNotFound() throws Exception {
        mockMvc.perform(adminGet("/platform/feedback/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    @Test
    void statusTransitionsRejectInvalidMoves() throws Exception {
        UUID fresh = insertFeedback(northId, "docente", null, null, "A", "NEW", "2026-12-10T15:00:00Z");
        UUID resolved = insertFeedback(northId, "docente", null, null, "B", "RESOLVED", "2026-12-11T15:00:00Z");

        mockMvc.perform(adminPut("/platform/feedback/" + fresh + "/status", "{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLATFORM_FEEDBACK_STATUS_TRANSITION_INVALID"));
        mockMvc.perform(adminPut("/platform/feedback/" + fresh + "/status", "{\"status\":\"NEW\"}")).andExpect(status().isConflict());
        mockMvc.perform(adminPut("/platform/feedback/" + resolved + "/status", "{\"status\":\"NEW\"}")).andExpect(status().isConflict());
        mockMvc.perform(adminPut("/platform/feedback/" + resolved + "/status", "{\"status\":\"RESOLVED\"}")).andExpect(status().isConflict());
        mockMvc.perform(adminPut("/platform/feedback/" + fresh + "/status", "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PLATFORM_FEEDBACK_REQUEST_INVALID"));
        mockMvc.perform(adminPut("/platform/feedback/" + fresh + "/status", "{\"status\":\"ARCHIVED\"}")).andExpect(status().isBadRequest());
        mockMvc.perform(adminPut("/platform/feedback/" + UUID.randomUUID() + "/status", "{\"status\":\"SEEN\"}")).andExpect(status().isNotFound());
        assertThat(statusOf(fresh)).isEqualTo("NEW");
        assertThat(statusOf(resolved)).isEqualTo("RESOLVED");
        assertThat(auditCount("PLATFORM_FEEDBACK_STATUS_CHANGED")).isZero();

        mockMvc.perform(adminPut("/platform/feedback/" + fresh + "/status", "{\"status\":\"SEEN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SEEN"));
        assertThat(auditCount("PLATFORM_FEEDBACK_STATUS_CHANGED")).isEqualTo(1);
    }

    @Test
    void resolvedCanBeReopened() throws Exception {
        UUID id = insertFeedback(northId, "docente", null, null, "A", "SEEN", "2026-12-10T15:00:00Z");

        mockMvc.perform(adminPut("/platform/feedback/" + id + "/status", "{\"status\":\"RESOLVED\"}")).andExpect(jsonPath("$.status").value("RESOLVED"));
        mockMvc.perform(adminPut("/platform/feedback/" + id + "/status", "{\"status\":\"SEEN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SEEN"))
                .andExpect(jsonPath("$.statusChangedAt").isNotEmpty());

        assertThat(statusOf(id)).isEqualTo("SEEN");
        assertThat(auditCount("PLATFORM_FEEDBACK_STATUS_CHANGED")).isEqualTo(2);
    }

    @Test
    void noteIsStoredWithTheAuthenticatedAuthorAndNeverReturnedByInstituteApi() throws Exception {
        UUID id = insertFeedback(northId, "docente", null, null, "A", "SEEN", "2026-12-10T15:00:00Z");
        Long otherPersonId = adminId + 1_000_000;
        String secretNote = "Llamar a la directora por este caso reservado";

        mockMvc.perform(adminPost("/platform/feedback/" + id + "/notes", "{\"body\":\"" + secretNote + "\",\"authorPersonId\":" + otherPersonId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.body").value(secretNote))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.authorName").value("Paula Plataforma"));

        assertThat(jdbc.queryForObject("select author_person_id from platform_feedback_note", Long.class)).isEqualTo(adminId);
        mockMvc.perform(adminGet("/platform/feedback/" + id))
                .andExpect(jsonPath("$.notes.length()").value(1))
                .andExpect(jsonPath("$.notes[0].body").value(secretNote));
        String directorToken = tokenOf("DIRECTOR");
        for (String path : List.of("/me/feedback-config", "/platform/feedback/" + id, "/platform/feedback")) {
            MvcResult result = mockMvc.perform(get(path).header("Authorization", "Bearer " + directorToken)).andReturn();
            assertThat(result.getResponse().getContentAsString()).doesNotContain(secretNote);
        }
    }

    @Test
    void noteRejectsBlankAndTooLongBodiesAndUnknownFeedback() throws Exception {
        UUID id = insertFeedback(northId, "docente", null, null, "A", "SEEN", "2026-12-10T15:00:00Z");

        mockMvc.perform(adminPost("/platform/feedback/" + id + "/notes", "{\"body\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PLATFORM_FEEDBACK_REQUEST_INVALID"));
        mockMvc.perform(adminPost("/platform/feedback/" + id + "/notes", "{\"body\":\"" + "a".repeat(1001) + "\"}")).andExpect(status().isBadRequest());
        mockMvc.perform(adminPost("/platform/feedback/" + id + "/notes", "{\"body\":\"" + "a".repeat(1000) + "\"}")).andExpect(status().isCreated());
        mockMvc.perform(adminPost("/platform/feedback/" + UUID.randomUUID() + "/notes", "{\"body\":\"hola\"}")).andExpect(status().isNotFound());
        assertThat(count("platform_feedback_note")).isEqualTo(1);
    }

    @Test
    void exportCsvNeutralizesFormulaCells() throws Exception {
        insertFeedbackWith(northId, "docente", "=HYPERLINK(\"http://x.test\")", "+54 11 5555", "-Ana", "@ana@example.org", "NEW", "2026-12-10T15:00:00Z");

        MvcResult result = mockMvc.perform(adminGet("/platform/feedback/export"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"feedback.csv\""))
                .andExpect(header().string("Cache-Control", "no-store, private"))
                .andReturn();

        byte[] body = result.getResponse().getContentAsByteArray();
        assertThat(body).startsWith((byte) 0xEF, (byte) 0xBB, (byte) 0xBF);
        String csv = new String(body, StandardCharsets.UTF_8);
        assertThat(csv).contains("\"'=HYPERLINK(\"\"http://x.test\"\")\"", "\"'+54 11 5555\"", "\"'-Ana\"", "\"'@ana@example.org\"");
        assertThat(csv).doesNotContain("\"=HYPERLINK");
    }

    @Test
    void exportCsvHonorsFiltersAndRowLimit() throws Exception {
        jdbc.update("""
                insert into platform_feedback (id, institute_id, external_id, active_role, reporter_name, reporter_email, title, detail, about_screen,
                    client_context, recent_errors, expected_attachments, status, submitted_at, received_at)
                select gen_random_uuid(), ?, gen_random_uuid(), 'docente', 'Ana', 'ana@example.org', 'Titulo ' || g, 'Detalle suficiente', false,
                    '{}', '[]', '[]', 'NEW', now(), now()
                from generate_series(1, 5001) g
                """, northId);
        UUID southResolved = insertFeedback(southId, "alumno", null, null, "Solo del sur", "RESOLVED", "2026-12-10T15:00:00Z");

        MvcResult north = mockMvc.perform(adminGet("/platform/feedback/export?instituteId=" + northId))
                .andExpect(header().string("X-Export-Truncated", "true"))
                .andReturn();
        MvcResult south = mockMvc.perform(adminGet("/platform/feedback/export?environment=DEV&status=RESOLVED"))
                .andExpect(header().string("X-Export-Truncated", "false"))
                .andReturn();

        String northCsv = north.getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(northCsv.split("\r\n")).hasSize(5001);
        assertThat(northCsv).doesNotContain("Solo del sur");
        String[] southLines = south.getResponse().getContentAsString(StandardCharsets.UTF_8).split("\r\n");
        assertThat(southLines).hasSize(2);
        assertThat(southLines[1]).contains(southResolved.toString(), "Solo del sur", "DEV", "Instituto Sur");
    }

    @Test
    void exportIsAudited() throws Exception {
        insertFeedback(northId, "docente", null, null, "A", "NEW", "2026-12-10T15:00:00Z");
        insertFeedback(northId, "docente", null, null, "B", "NEW", "2026-12-11T15:00:00Z");

        mockMvc.perform(adminGet("/platform/feedback/export")).andExpect(status().isOk());

        Map<String, Object> entry = jdbc.queryForMap("select action, actor_person_id, actor_role, after_value, entity_id from audit_log where entity_type = 'PLATFORM_FEEDBACK'");
        assertThat(entry.get("action")).isEqualTo("PLATFORM_FEEDBACK_EXPORTED");
        assertThat(entry.get("actor_person_id")).isEqualTo(adminId);
        assertThat(entry.get("actor_role")).isEqualTo("PLATFORM_ADMIN");
        assertThat(entry.get("after_value")).isEqualTo("rows=2");
    }

    @Test
    void attachmentIsServedWithRealContentTypeNoSniffAndNoStore() throws Exception {
        UUID id = insertFeedback(northId, "docente", null, null, "A", "SEEN", "2026-12-10T15:00:00Z");
        byte[] png = signedImage(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}, 64);
        byte[] jpeg = signedImage(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}, 64);
        jdbc.update("update platform_feedback set expected_attachments = ?::jsonb where id = ?", expectedJson(png.length, jpeg.length), id);
        storeAttachment(id, 1, png, "image/png");
        storeAttachment(id, 2, jpeg, "image/jpeg");

        MvcResult pngResult = mockMvc.perform(adminGet("/platform/feedback/" + id + "/attachments/1"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Cache-Control", "no-store, private"))
                .andReturn();
        mockMvc.perform(adminGet("/platform/feedback/" + id + "/attachments/2")).andExpect(header().string("Content-Type", "image/jpeg"));

        assertThat(pngResult.getResponse().getContentAsByteArray()).isEqualTo(png);
        mockMvc.perform(adminGet("/platform/feedback/" + id + "/attachments/3")).andExpect(status().isNotFound());
        mockMvc.perform(adminGet("/platform/feedback/" + id + "/attachments/9")).andExpect(status().isNotFound());
        mockMvc.perform(adminGet("/platform/feedback/" + UUID.randomUUID() + "/attachments/1")).andExpect(status().isNotFound());
    }

    @Test
    void detailListsPendingImagesWhenTheExpectedPositionIsNotUploadedYet() throws Exception {
        UUID id = insertFeedback(northId, "docente", null, null, "A", "SEEN", "2026-12-10T15:00:00Z");
        byte[] png = signedImage(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}, 64);
        jdbc.update("update platform_feedback set expected_attachments = ?::jsonb where id = ?", expectedJson(png.length, 128), id);
        storeAttachment(id, 1, png, "image/png");

        mockMvc.perform(adminGet("/platform/feedback/" + id))
                .andExpect(jsonPath("$.attachments.length()").value(2))
                .andExpect(jsonPath("$.attachments[0].position").value(1))
                .andExpect(jsonPath("$.attachments[0].state").value("AVAILABLE"))
                .andExpect(jsonPath("$.attachments[1].position").value(2))
                .andExpect(jsonPath("$.attachments[1].state").value("PENDING"));
        mockMvc.perform(adminGet("/platform/feedback/" + id + "/attachments/2")).andExpect(status().isNotFound());
    }

    @Test
    void auditLogDoesNotContainFeedbackText() throws Exception {
        UUID id = insertFeedbackWith(northId, "docente", "Titulo secreto del reclamo", "Detalle secreto del reclamo", REPORTER_NAME, REPORTER_EMAIL, "NEW",
                "2026-12-10T15:00:00Z");
        String noteText = "Nota secreta del dueño";

        mockMvc.perform(adminGet("/platform/feedback/" + id)).andExpect(status().isOk());
        mockMvc.perform(adminPut("/platform/feedback/" + id + "/status", "{\"status\":\"RESOLVED\"}")).andExpect(status().isOk());
        mockMvc.perform(adminPost("/platform/feedback/" + id + "/notes", "{\"body\":\"" + noteText + "\"}")).andExpect(status().isCreated());
        mockMvc.perform(adminGet("/platform/feedback/export")).andExpect(status().isOk());

        List<Map<String, Object>> entries = jdbc.queryForList("select * from audit_log where entity_type = 'PLATFORM_FEEDBACK' order by id");
        assertThat(entries).extracting(entry -> entry.get("action"))
                .containsExactlyInAnyOrder("PLATFORM_FEEDBACK_STATUS_CHANGED", "PLATFORM_FEEDBACK_STATUS_CHANGED", "PLATFORM_FEEDBACK_NOTE_ADDED", "PLATFORM_FEEDBACK_EXPORTED");
        String everything = entries.toString();
        assertThat(everything).doesNotContain("secreto", noteText);
        assertThat(entries).filteredOn(entry -> entry.get("action").equals("PLATFORM_FEEDBACK_STATUS_CHANGED"))
                .allSatisfy(entry -> assertThat(entry.get("before_value")).isEqualTo(id.toString()));
        String auditApi = mockMvc.perform(adminGet("/platform/audit-log?entityType=PLATFORM_FEEDBACK&size=50")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertThat(auditApi).contains("PLATFORM_FEEDBACK_NOTE_ADDED").doesNotContain("secreto");
    }

    @Test
    void reporterContactIsNotInAuditLogNorMetrics() throws Exception {
        UUID id = insertFeedback(northId, "docente", null, null, "A", "NEW", "2026-12-10T15:00:00Z");

        mockMvc.perform(adminGet("/platform/feedback")).andExpect(status().isOk());
        mockMvc.perform(adminGet("/platform/feedback/" + id)).andExpect(status().isOk());
        mockMvc.perform(adminPut("/platform/feedback/" + id + "/status", "{\"status\":\"RESOLVED\"}")).andExpect(status().isOk());
        mockMvc.perform(adminPost("/platform/feedback/" + id + "/notes", "{\"body\":\"Escribir a Rosario\"}")).andExpect(status().isCreated());
        mockMvc.perform(adminGet("/platform/feedback/export")).andExpect(status().isOk());

        String auditRows = jdbc.queryForList("select * from audit_log").toString();
        assertThat(auditRows).doesNotContain(REPORTER_EMAIL, REPORTER_NAME);
        List<String> metricTexts = new ArrayList<>();
        for (Meter meter : meterRegistry.getMeters()) {
            metricTexts.add(meter.getId().getName());
            meter.getId().getTags().stream().map(Tag::getValue).forEach(metricTexts::add);
        }
        assertThat(metricTexts).noneMatch(text -> text.contains(REPORTER_EMAIL) || text.contains(REPORTER_NAME) || text.contains("rosario"));
    }

    @Test
    void directorGetsForbiddenOnPlatformFeedback() throws Exception {
        UUID id = insertFeedback(northId, "docente", null, null, "A", "NEW", "2026-12-10T15:00:00Z");
        String token = "Bearer " + tokenOf("DIRECTOR");

        mockMvc.perform(get("/platform/feedback").header("Authorization", token)).andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/feedback/" + id).header("Authorization", token)).andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/feedback/export").header("Authorization", token)).andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/feedback/" + id + "/attachments/1").header("Authorization", token)).andExpect(status().isForbidden());
        mockMvc.perform(put("/platform/feedback/" + id + "/status").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"SEEN\"}")).andExpect(status().isForbidden());
        mockMvc.perform(post("/platform/feedback/" + id + "/notes").header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"body\":\"hola\"}")).andExpect(status().isForbidden());
        assertThat(statusOf(id)).isEqualTo("NEW");
        assertThat(count("platform_feedback_note")).isZero();
    }

    @Test
    void institutionRolesGetForbiddenOnPlatformFeedback() throws Exception {
        UUID id = insertFeedback(northId, "docente", null, null, "A", "NEW", "2026-12-10T15:00:00Z");

        for (String role : List.of("ALUMNO", "DOCENTE", "PRECEPTOR", "ADMINISTRATIVO", "SUBDIRECTOR", "DIRECTOR")) {
            String token = "Bearer " + tokenOf(role);
            mockMvc.perform(get("/platform/feedback").header("Authorization", token)).andExpect(status().isForbidden());
            mockMvc.perform(get("/platform/feedback/" + id).header("Authorization", token)).andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/platform/feedback")).andExpect(status().isUnauthorized());
        assertThat(statusOf(id)).isEqualTo("NEW");
    }

    @Test
    void noFeedbackReadEndpointExistsOutsidePlatformPath() throws Exception {
        String raw = mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode paths = MAPPER.readTree(raw).get("paths");
        List<String> feedbackReadsAndWrites = new ArrayList<>();
        paths.propertyNames().forEach(path -> {
            if (!path.toLowerCase().contains("feedback")) {
                return;
            }
            for (String method : List.of("get", "put", "patch", "delete")) {
                if (paths.get(path).has(method)) {
                    feedbackReadsAndWrites.add(method.toUpperCase() + " " + path);
                }
            }
        });

        assertThat(feedbackReadsAndWrites).contains("GET /platform/feedback", "GET /platform/feedback/{id}", "PUT /platform/feedback/{id}/status");
        List<String> outsidePlatformFeedback = feedbackReadsAndWrites.stream()
                .filter(operation -> !operation.split(" ")[1].startsWith("/platform/feedback"))
                .toList();
        assertThat(outsidePlatformFeedback).containsExactlyInAnyOrder("GET /me/feedback-config", "PUT /platform-sync/feedback/{messageId}/attachments/{position}");
    }

    private MvcResult list(String query) throws Exception {
        return mockMvc.perform(adminGet("/platform/feedback" + (query.isEmpty() ? "" : "?" + query))).andExpect(status().isOk()).andReturn();
    }

    private List<UUID> idsOf(MvcResult result) throws Exception {
        JsonNode items = MAPPER.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8)).get("items");
        List<UUID> ids = new ArrayList<>();
        items.forEach(item -> ids.add(UUID.fromString(item.get("id").asString())));
        return ids;
    }

    private MockHttpServletRequestBuilder adminGet(String path) {
        return get(path).header("Authorization", "Bearer " + adminToken);
    }

    private MockHttpServletRequestBuilder adminPut(String path, String body) {
        return put(path).header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockHttpServletRequestBuilder adminPost(String path, String body) {
        return post(path).header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private String tokenOf(String roleName) {
        Person person = transactions.execute(status -> persistPerson(roleName, "Persona", roleName));
        return jwtService.generateAccessToken(person);
    }

    private Long insertInstitute(String name, String environment) {
        return jdbc.queryForObject("insert into platform_institute (name, web_address, environment, created_at, created_by_id) values (?, ?, ?, now(), ?) returning id",
                Long.class, name, "https://" + name.toLowerCase().replace(' ', '-') + ".example.org", environment, adminId);
    }

    private UUID insertFeedback(Long instituteId, String role, String screenPattern, String screenName, String title, String status, String submittedAt) {
        return insertRow(instituteId, role, screenPattern, screenName, title, "Detalle suficiente del problema", REPORTER_NAME, REPORTER_EMAIL, status, submittedAt);
    }

    private UUID insertFeedbackWith(Long instituteId, String role, String title, String detail, String reporterName, String reporterEmail, String status, String submittedAt) {
        return insertRow(instituteId, role, null, null, title, detail, reporterName, reporterEmail, status, submittedAt);
    }

    private UUID insertRow(Long instituteId, String role, String screenPattern, String screenName, String title, String detail, String reporterName,
                           String reporterEmail, String status, String submittedAt) {
        UUID id = UUID.randomUUID();
        Timestamp submitted = Timestamp.from(Instant.parse(submittedAt));
        jdbc.update("""
                insert into platform_feedback (id, institute_id, external_id, active_role, reporter_name, reporter_email, title, detail, about_screen,
                    screen_pattern, screen_name, client_context, recent_errors, expected_attachments, app_version, backend_version, status, submitted_at, received_at)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, '[]'::jsonb, '53.0.1', '53.0.1', ?, ?, ?)
                """, id, instituteId, UUID.randomUUID(), role, reporterName, reporterEmail, title, detail, screenPattern != null, screenPattern, screenName,
                "{\"viewport\":\"1280x720\",\"browser\":\"Chrome\"}", "[{\"at\":\"2026-12-10T14:59:00Z\",\"scope\":\"api\",\"name\":\"ApiError\",\"message\":\"Error\",\"status\":500,\"code\":null,\"requestId\":null}]",
                status, submitted, submitted);
        return id;
    }

    private void storeAttachment(UUID feedbackId, int position, byte[] content, String contentType) {
        StoredFeedbackImage stored = fileStorageService.storeFeedbackImage(feedbackId, content, contentType);
        jdbc.update("insert into platform_feedback_attachment (id, feedback_id, position, storage_path, content_type, size_bytes, sha256) values (?, ?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), feedbackId, position, stored.relativePath(), stored.contentType(), stored.sizeBytes(), stored.sha256());
    }

    private static byte[] signedImage(byte[] signature, int size) {
        byte[] content = new byte[size];
        System.arraycopy(signature, 0, content, 0, signature.length);
        return content;
    }

    private static String expectedJson(int firstSize, int secondSize) {
        return "[{\"position\":1,\"contentType\":\"image/png\",\"sizeBytes\":" + firstSize + ",\"sha256\":\"" + "a".repeat(64)
                + "\"},{\"position\":2,\"contentType\":\"image/jpeg\",\"sizeBytes\":" + secondSize + ",\"sha256\":\"" + "b".repeat(64) + "\"}]";
    }

    private String statusOf(UUID id) {
        return jdbc.queryForObject("select status from platform_feedback where id = ?", String.class, id);
    }

    private Instant statusChangedAtOf(UUID id) {
        return jdbc.queryForObject("select status_changed_at from platform_feedback where id = ?", Timestamp.class, id).toInstant();
    }

    private int auditCount(String action) {
        return jdbc.queryForObject("select count(*) from audit_log where action = ?", Integer.class, action);
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }

    private Person persistPerson(String roleName, String name, String lastname) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername(roleName.toLowerCase() + "." + suffix);
        person.setEmail(roleName.toLowerCase() + "." + suffix + "@example.com");
        person.setName(name);
        person.setLastname(lastname);
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
