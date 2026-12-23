package com.red_escuela.backend.feedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.feedback.specialist.FeedbackSettings;
import com.red_escuela.backend.testsupport.PreceptorTestFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

@SpringBootTest
@ActiveProfiles("test")
class FeedbackSubmissionIT extends AbstractIntegrationTest {

    private static final int MB = 1024 * 1024;
    private static final String TITLE = "No puedo cargar la nota";
    private static final String DETAIL = "Al tocar Guardar se queda cargando.";

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PreceptorTestFactory people;
    @Autowired private FeedbackSettings feedbackSettings;
    @Value("${app.uploads.directory}") private String uploadsDirectory;

    private Long teacherId;

    @BeforeEach
    void createTeacher() {
        teacherId = people.createPersonWithRole("DOCENTE");
    }

    @AfterEach
    void restoreSettingsAndClearSubmissions() {
        SecurityContextHolder.clearContext();
        jdbc.update("delete from feedback_submission");
        feedbackSettings.setEnabled(true);
        feedbackSettings.setDailyLimit(20);
        feedbackSettings.setPendingPerPersonLimit(20);
        feedbackSettings.setPendingGlobalLimit(500);
    }

    @Test
    void submitFeedbackStoresSubmissionAndReturnsPending() throws Exception {
        byte[] png = pngOfSize(2048);

        ResultActions result = submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of(image("images", "captura.png", "image/png", png)));

        result.andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING")).andExpect(jsonPath("$.id").isNotEmpty());
        Map<String, Object> row = jdbc.queryForMap("select * from feedback_submission");
        assertThat(row.get("submitted_by_person_id")).isEqualTo(teacherId);
        assertThat(row.get("active_role")).isEqualTo("docente");
        assertThat(row.get("title")).isEqualTo(TITLE);
        assertThat(row.get("detail")).isEqualTo(DETAIL);
        assertThat(row.get("status")).isEqualTo("PENDING");
        assertThat(row.get("attempts")).isEqualTo(0);
        assertThat(row.get("about_screen")).isEqualTo(true);
        assertThat(row.get("screen_pattern")).isEqualTo("/docente/comisiones/:id/notas");
        assertThat(row.get("client_context").toString()).contains("\"viewport\"").contains("390x840");
        Map<String, Object> attachment = jdbc.queryForMap("select * from feedback_attachment");
        assertThat(((Number) attachment.get("position")).intValue()).isEqualTo(1);
        assertThat(attachment.get("content_type")).isEqualTo("image/png");
        assertThat(attachment.get("size_bytes")).isEqualTo(png.length);
        assertThat(attachment.get("sha256")).isEqualTo(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(png)));
        Path stored = Path.of(uploadsDirectory).resolve((String) attachment.get("storage_path"));
        assertThat(stored).exists();
        assertThat(stored.toString()).contains("feedback").contains(row.get("id").toString()).endsWith(".png");
        assertThat(Files.readAllBytes(stored)).isEqualTo(png);
    }

    @Test
    void submitFeedbackStoresJpegWithJpgExtensionByRealContentEvenIfDeclaredAsPng() throws Exception {
        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of(image("images", "foto.png", "image/png", jpegOfSize(512))))
                .andExpect(status().isCreated());

        Map<String, Object> attachment = jdbc.queryForMap("select content_type, storage_path from feedback_attachment");
        assertThat(attachment.get("content_type")).isEqualTo("image/jpeg");
        assertThat((String) attachment.get("storage_path")).endsWith(".jpg");
    }

    @Test
    void submitFeedbackWithoutImagesStoresOnlyTheSubmission() throws Exception {
        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of()).andExpect(status().isCreated());

        assertThat(count("feedback_submission")).isEqualTo(1);
        assertThat(count("feedback_attachment")).isZero();
    }

    @Test
    void submitFeedbackRejectsTitleShorterThanThree() throws Exception {
        submit(teacherId, "DOCENTE", validMeta("ab", DETAIL), List.of())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("FEEDBACK_INVALID"));

        assertThat(count("feedback_submission")).isZero();
    }

    @Test
    void submitFeedbackRejectsDetailLongerThanFourThousand() throws Exception {
        submit(teacherId, "DOCENTE", validMeta(TITLE, "x".repeat(4001)), List.of())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("FEEDBACK_INVALID"));
    }

    @Test
    void submitFeedbackAcceptsDetailOfExactlyFourThousandAndTitleOfExactlyOneHundredTwenty() throws Exception {
        submit(teacherId, "DOCENTE", validMeta("t".repeat(120), "x".repeat(4000)), List.of()).andExpect(status().isCreated());
    }

    @Test
    void submitFeedbackRejectsControlCharactersInDetail() throws Exception {
        submit(teacherId, "DOCENTE", validMeta(TITLE, "Detalle con control \\u0007 en el medio"), List.of())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("FEEDBACK_INVALID"));
    }

    @Test
    void submitFeedbackRejectsFourthImage() throws Exception {
        List<MockMultipartFile> images = List.of(png("1"), png("2"), png("3"), png("4"));

        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), images)
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("FEEDBACK_TOO_MANY_ATTACHMENTS"));
    }

    @Test
    void submitFeedbackRejectsImageLargerThanFiveMegabytes() throws Exception {
        MockMultipartFile tooLarge = image("images", "grande.png", "image/png", pngOfSize(5 * MB + 1));

        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of(tooLarge))
                .andExpect(status().isPayloadTooLarge()).andExpect(jsonPath("$.code").value("FEEDBACK_ATTACHMENT_TOO_LARGE"));
    }

    @Test
    void submitFeedbackAcceptsImageOfExactlyFiveMegabytes() throws Exception {
        MockMultipartFile limit = image("images", "limite.png", "image/png", pngOfSize(5 * MB));

        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of(limit)).andExpect(status().isCreated());
    }

    @Test
    void submitFeedbackRejectsTotalLargerThanTenMegabytes() throws Exception {
        List<MockMultipartFile> images = List.of(
                image("images", "a.png", "image/png", pngOfSize(4 * MB)),
                image("images", "b.png", "image/png", pngOfSize(4 * MB)),
                image("images", "c.png", "image/png", pngOfSize(2 * MB + 1)));

        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), images)
                .andExpect(status().isPayloadTooLarge()).andExpect(jsonPath("$.code").value("FEEDBACK_ATTACHMENT_TOO_LARGE"));
    }

    @Test
    void submitFeedbackRejectsImageWhoseContentIsNotImageDespiteDeclaredType() throws Exception {
        MockMultipartFile disguised = image("images", "texto.png", "image/png", "no soy una imagen".getBytes(StandardCharsets.UTF_8));

        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of(disguised))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.code").value("FEEDBACK_ATTACHMENT_TYPE_UNSUPPORTED"));

        assertThat(count("feedback_submission")).isZero();
    }

    @Test
    void submitFeedbackRejectsSvgAndWebp() throws Exception {
        MockMultipartFile svg = image("images", "dibujo.svg", "image/svg+xml", "<svg xmlns=\"http://www.w3.org/2000/svg\"/>".getBytes(StandardCharsets.UTF_8));
        byte[] webpBytes = new byte[]{'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P', 'V', 'P', '8', ' '};
        MockMultipartFile webp = image("images", "foto.webp", "image/webp", webpBytes);

        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of(svg)).andExpect(status().isUnsupportedMediaType());
        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of(webp)).andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void failedImageRollsBackTheSubmissionAndRemovesTheFilesAlreadyWritten() throws Exception {
        long filesBefore = filesStoredUnderFeedback();
        MockMultipartFile valid = image("images", "ok.png", "image/png", pngOfSize(256));
        MockMultipartFile invalid = image("images", "mala.png", "image/png", "basura".getBytes(StandardCharsets.UTF_8));

        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of(valid, invalid)).andExpect(status().isUnsupportedMediaType());

        assertThat(count("feedback_submission")).isZero();
        assertThat(count("feedback_attachment")).isZero();
        assertThat(filesStoredUnderFeedback()).isEqualTo(filesBefore);
    }

    @Test
    void submitFeedbackIgnoresClientSuppliedInstituteAndEnvironment() throws Exception {
        String meta = """
                {"title":"%s","detail":"%s","activeRole":"docente","aboutScreen":false,
                 "instituteId":999,"environment":"PROD","institute":"Otro instituto","submittedByPersonId":1,
                 "clientContext":{"viewport":"390x840","environment":"PROD","instituteId":999}}
                """.formatted(TITLE, DETAIL);

        submit(teacherId, "DOCENTE", meta, List.of()).andExpect(status().isCreated());

        Map<String, Object> row = jdbc.queryForMap("select submitted_by_person_id, client_context::text as client_context from feedback_submission");
        assertThat(row.get("submitted_by_person_id")).isEqualTo(teacherId);
        assertThat((String) row.get("client_context")).doesNotContain("PROD").doesNotContain("999");
    }

    @Test
    void submitFeedbackRejectsActiveRoleNotOwnedByUser() throws Exception {
        String meta = validMeta(TITLE, DETAIL).replace("\"activeRole\":\"docente\"", "\"activeRole\":\"director\"");

        submit(teacherId, "DOCENTE", meta, List.of())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("FEEDBACK_INVALID"));
    }

    @Test
    void submitFeedbackRejectsScreenPatternWhenFeedbackIsNotAboutTheScreen() throws Exception {
        String meta = validMeta(TITLE, DETAIL).replace("\"aboutScreen\":true", "\"aboutScreen\":false");

        submit(teacherId, "DOCENTE", meta, List.of())
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("FEEDBACK_INVALID"));
    }

    @Test
    void submitFeedbackStoresNoScreenWhenFeedbackIsGeneral() throws Exception {
        String meta = """
                {"title":"%s","detail":"%s","activeRole":"docente","aboutScreen":false}
                """.formatted(TITLE, DETAIL);

        submit(teacherId, "DOCENTE", meta, List.of()).andExpect(status().isCreated());

        Map<String, Object> row = jdbc.queryForMap("select about_screen, screen_pattern, screen_name from feedback_submission");
        assertThat(row.get("about_screen")).isEqualTo(false);
        assertThat(row.get("screen_pattern")).isNull();
        assertThat(row.get("screen_name")).isNull();
    }

    @Test
    void submitFeedbackRejectsScreenPatternThatCarriesQueryOrIds() throws Exception {
        String meta = validMeta(TITLE, DETAIL).replace("/docente/comisiones/:id/notas", "/docente/comisiones/15/notas?x=1");

        submit(teacherId, "DOCENTE", meta, List.of()).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("FEEDBACK_INVALID"));
    }

    @Test
    void submitFeedbackReturnsNotFoundWhenFeedbackIsDisabled() throws Exception {
        feedbackSettings.setEnabled(false);

        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of()).andExpect(status().isNotFound());

        assertThat(count("feedback_submission")).isZero();
    }

    @Test
    void platformAdminCannotSubmitFeedback() throws Exception {
        submit(teacherId, "PLATFORM_ADMIN", validMeta(TITLE, DETAIL), List.of()).andExpect(status().isForbidden());

        assertThat(count("feedback_submission")).isZero();
    }

    @Test
    void anonymousCannotSubmitFeedback() throws Exception {
        mockMvc.perform(multipartRequest(validMeta(TITLE, DETAIL), List.of())).andExpect(status().isUnauthorized());
    }

    @Test
    void identicalSubmissionWithinTwentyFourHoursIsNotDuplicated() throws Exception {
        String firstId = submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of())
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        submit(teacherId, "DOCENTE", validMeta("  " + TITLE + "  ", DETAIL), List.of())
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.id").value(JsonPath.<String>read(firstId, "$.id")));

        assertThat(count("feedback_submission")).isEqualTo(1);
    }

    @Test
    void identicalSubmissionAfterTwentyFourHoursIsStoredAgain() throws Exception {
        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of()).andExpect(status().isCreated());
        jdbc.update("update feedback_submission set created_at = created_at - interval '25 hours'");

        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of()).andExpect(status().isCreated());

        assertThat(count("feedback_submission")).isEqualTo(2);
    }

    @Test
    void identicalTextFromAnotherPersonIsStored() throws Exception {
        Long otherTeacherId = people.createPersonWithRole("DOCENTE");
        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of()).andExpect(status().isCreated());

        submit(otherTeacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of()).andExpect(status().isCreated());

        assertThat(count("feedback_submission")).isEqualTo(2);
    }

    @Test
    void backlogLimitPerPersonReturnsTooManyRequests() throws Exception {
        feedbackSettings.setPendingPerPersonLimit(2);
        submit(teacherId, "DOCENTE", validMeta("Primero", DETAIL), List.of()).andExpect(status().isCreated());
        submit(teacherId, "DOCENTE", validMeta("Segundo", DETAIL), List.of()).andExpect(status().isCreated());

        submit(teacherId, "DOCENTE", validMeta("Tercero", DETAIL), List.of())
                .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.code").value("FEEDBACK_BACKLOG_FULL"));

        assertThat(count("feedback_submission")).isEqualTo(2);
    }

    @Test
    void backlogLimitOfOnePersonDoesNotBlockAnother() throws Exception {
        feedbackSettings.setPendingPerPersonLimit(1);
        Long otherTeacherId = people.createPersonWithRole("DOCENTE");
        submit(teacherId, "DOCENTE", validMeta("Primero", DETAIL), List.of()).andExpect(status().isCreated());

        submit(otherTeacherId, "DOCENTE", validMeta("Primero", DETAIL), List.of()).andExpect(status().isCreated());
    }

    @Test
    void sentSubmissionsDoNotCountAgainstThePendingBacklog() throws Exception {
        feedbackSettings.setPendingPerPersonLimit(1);
        submit(teacherId, "DOCENTE", validMeta("Primero", DETAIL), List.of()).andExpect(status().isCreated());
        jdbc.update("update feedback_submission set status = 'SENT', sent_at = now()");

        submit(teacherId, "DOCENTE", validMeta("Segundo", DETAIL), List.of()).andExpect(status().isCreated());
    }

    @Test
    void globalBacklogLimitReturnsTooManyRequestsToEveryone() throws Exception {
        feedbackSettings.setPendingGlobalLimit(1);
        Long otherTeacherId = people.createPersonWithRole("DOCENTE");
        submit(otherTeacherId, "DOCENTE", validMeta("De otra persona", DETAIL), List.of()).andExpect(status().isCreated());

        submit(teacherId, "DOCENTE", validMeta("Mio", DETAIL), List.of())
                .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.code").value("FEEDBACK_BACKLOG_FULL"));
    }

    @Test
    void dailyLimitPerPersonReturnsTooManyRequests() throws Exception {
        feedbackSettings.setDailyLimit(2);
        submit(teacherId, "DOCENTE", validMeta("Primero", DETAIL), List.of()).andExpect(status().isCreated());
        submit(teacherId, "DOCENTE", validMeta("Segundo", DETAIL), List.of()).andExpect(status().isCreated());

        submit(teacherId, "DOCENTE", validMeta("Tercero", DETAIL), List.of())
                .andExpect(status().isTooManyRequests()).andExpect(jsonPath("$.code").value("FEEDBACK_RATE_LIMITED"))
                .andExpect(header().exists("Retry-After"));
    }

    @Test
    void dailyLimitCountsOnlyTheLastTwentyFourHours() throws Exception {
        feedbackSettings.setDailyLimit(1);
        submit(teacherId, "DOCENTE", validMeta("Primero", DETAIL), List.of()).andExpect(status().isCreated());
        jdbc.update("update feedback_submission set created_at = created_at - interval '25 hours', status = 'SENT'");

        submit(teacherId, "DOCENTE", validMeta("Segundo", DETAIL), List.of()).andExpect(status().isCreated());
    }

    @Test
    void getFeedbackConfigReturnsLimitsAndEnabledFlag() throws Exception {
        mockMvc.perform(get("/me/feedback-config").with(user(teacherId.toString()).roles("DOCENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.maxImages").value(3))
                .andExpect(jsonPath("$.maxImageBytes").value(5 * MB))
                .andExpect(jsonPath("$.maxTotalBytes").value(10 * MB))
                .andExpect(jsonPath("$.titleMax").value(120))
                .andExpect(jsonPath("$.detailMax").value(4000));
    }

    @Test
    void getFeedbackConfigReportsDisabledWithoutFailing() throws Exception {
        feedbackSettings.setEnabled(false);

        mockMvc.perform(get("/me/feedback-config").with(user(teacherId.toString()).roles("DOCENTE")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(false));
    }

    @Test
    void platformAdminCannotReadFeedbackConfig() throws Exception {
        mockMvc.perform(get("/me/feedback-config").with(user(teacherId.toString()).roles("PLATFORM_ADMIN"))).andExpect(status().isForbidden());
    }

    @Test
    void instituteRolesHaveNoRouteToReadStoredFeedback() throws Exception {
        submit(teacherId, "DOCENTE", validMeta(TITLE, DETAIL), List.of()).andExpect(status().isCreated());
        String id = jdbc.queryForObject("select id::text from feedback_submission", String.class);

        mockMvc.perform(get("/feedback").with(user(teacherId.toString()).roles("DOCENTE"))).andExpect(status().is4xxClientError());
        mockMvc.perform(get("/feedback/" + id).with(user(teacherId.toString()).roles("DOCENTE"))).andExpect(status().is4xxClientError());
        mockMvc.perform(get("/feedback/" + id + "/attachments/1").with(user(teacherId.toString()).roles("DIRECTOR"))).andExpect(status().is4xxClientError());
    }

    private ResultActions submit(Long personId, String role, String meta, List<MockMultipartFile> images) throws Exception {
        return mockMvc.perform(multipartRequest(meta, images).with(user(personId.toString()).roles(role)));
    }

    private MockMultipartHttpServletRequestBuilder multipartRequest(String meta, List<MockMultipartFile> images) {
        MockMultipartHttpServletRequestBuilder request = multipart("/feedback")
                .file(new MockMultipartFile("meta", "", MediaType.APPLICATION_JSON_VALUE, meta.getBytes(StandardCharsets.UTF_8)));
        images.forEach(request::file);
        return request;
    }

    private static String validMeta(String title, String detail) {
        return """
                {"title":"%s","detail":"%s","activeRole":"docente","aboutScreen":true,
                 "screenPattern":"/docente/comisiones/:id/notas","screenName":"Notas de la comisión",
                 "clientContext":{"viewport":"390x840","dpr":3,"pwa":true,"theme":"dark","online":true,"browser":"Chrome 131","appVersion":"53.0.1"},
                 "recentErrors":[{"at":"2026-12-21T14:02:50Z","scope":"screen","name":"ApiError","message":"ApiError status=500 code=GRADE_SAVE_FAILED","status":500,"code":"GRADE_SAVE_FAILED","requestId":"abc"}]}
                """.formatted(title, detail);
    }

    private static MockMultipartFile png(String name) {
        return image("images", name + ".png", "image/png", pngOfSize(128));
    }

    private static MockMultipartFile image(String part, String fileName, String contentType, byte[] content) {
        return new MockMultipartFile(part, fileName, contentType, content);
    }

    private static byte[] pngOfSize(int size) {
        byte[] content = new byte[size];
        byte[] signature = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        System.arraycopy(signature, 0, content, 0, signature.length);
        return content;
    }

    private static byte[] jpegOfSize(int size) {
        byte[] content = new byte[size];
        content[0] = (byte) 0xFF;
        content[1] = (byte) 0xD8;
        content[2] = (byte) 0xFF;
        return content;
    }

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }

    private long filesStoredUnderFeedback() throws IOException {
        Path feedbackDirectory = Path.of(uploadsDirectory).resolve("feedback");
        if (!Files.exists(feedbackDirectory)) {
            return 0;
        }
        try (Stream<Path> paths = Files.walk(feedbackDirectory)) {
            return paths.filter(Files::isRegularFile).count();
        }
    }
}
