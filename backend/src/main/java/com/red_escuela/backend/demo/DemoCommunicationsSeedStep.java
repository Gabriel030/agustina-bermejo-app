package com.red_escuela.backend.demo;

import com.red_escuela.backend.identity.api.DemoStudentIdentityCompleter;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("demo")
public class DemoCommunicationsSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 90;

    private static final long FIRST_INCOMING_DNI = 42300001L;
    private static final String SYSTEM_PASSWORD_PLACEHOLDER = "Test1234";
    private static final int INCOMING_STUDENTS_PER_WAVE = 5;

    private final DemoSeedSession session;
    private final JdbcTemplate jdbcTemplate;
    private final DemoStudentIdentityCompleter identityCompleter;

    public DemoCommunicationsSeedStep(DemoSeedSession session, JdbcTemplate jdbcTemplate, DemoStudentIdentityCompleter identityCompleter) {
        this.session = session;
        this.jdbcTemplate = jdbcTemplate;
        this.identityCompleter = identityCompleter;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "comunicaciones, oleadas y presupuesto";
    }

    @Override
    public void seed(DemoDataset dataset) {
        seedNews();
        seedBroadcasts();
        seedAnnouncements();
        seedBudgets();
        seedInvitationWaves();
    }

    private void seedNews() {
        long openEnrollment = createNews("Inscripciones abiertas 2027", "Ya podés inscribirte a las carreras y cursos del ciclo lectivo 2027.", "/catalogo");
        long calendar = createNews("Calendario de mesas de examen", "Consultá las fechas de las mesas de diciembre y febrero.", null);
        createNews("Cierre administrativo de fin de año", "La administración atiende hasta el 23 de diciembre.", null);
        session.api().post(DemoPersona.DIRECTOR, "/news-items/" + openEnrollment + "/publish", null);
        session.api().post(DemoPersona.DIRECTOR, "/news-items/" + calendar + "/publish", null);
    }

    private long createNews(String title, String body, String linkUrl) {
        Map<String, Object> news = new LinkedHashMap<>();
        news.put("title", title);
        news.put("body", body);
        if (linkUrl != null) {
            news.put("linkUrl", linkUrl);
        }
        return session.api().post(DemoPersona.DIRECTOR, "/news-items", news).get("id").asLong();
    }

    private void seedBroadcasts() {
        jdbcTemplate.update("update person set email_verified = true where email like '%@demo.local'");
        long sent = createBroadcast("Aviso de inicio de clases 2027", "Comienzo del ciclo lectivo 2027",
                "Les recordamos que las clases del ciclo lectivo 2027 comienzan el primer lunes de marzo.",
                Map.of("key", "STAFF_ROLE", "value", "DOCENTE"));
        long cancelled = createBroadcast("Recordatorio de documentación pendiente", "Documentación pendiente",
                "Te pedimos que completes tu documentación en Secretaría antes de fin de año.",
                Map.of("key", "STAFF_ROLE", "value", "PRECEPTOR"));
        createBroadcast("Reunión de cierre de año", "Reunión de cierre de año",
                "Convocamos a todo el estudiantado a la reunión de cierre de año.",
                Map.of("key", "ENROLLMENT_STATUS", "value", "IN_COURSE"));
        session.api().post(DemoPersona.ADMIN, "/broadcasts/" + sent + "/confirm", null);
        session.api().post(DemoPersona.ADMIN, "/broadcasts/" + cancelled + "/cancel", Map.of("reason", "Se unificó con el aviso de inicio de clases."));
    }

    private long createBroadcast(String name, String subject, String body, Map<String, Object> criterion) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("name", name);
        request.put("channel", "EMAIL");
        request.put("category", "INSTITUTIONAL");
        request.put("segmentSpec", Map.of("version", 1, "quantifier", "ALL", "criteria", List.of(criterion)));
        request.put("subject", subject);
        request.put("bodyText", body);
        return session.api().post(DemoPersona.ADMIN, "/broadcasts", request).get("id").asLong();
    }

    private void seedAnnouncements() {
        Long sectionId = jdbcTemplate.queryForObject("select program_section_id from subject_section_instructor where instructor_id = "
                + "(select id from instructor where person_id = (select id from person where username = ?)) order by id limit 1", Long.class, DemoPersona.TEACHER);
        postAnnouncement(sectionId, "Cambio de aula para la clase del jueves", "La clase del jueves se dicta en el Aula 4.", "SCHEDULING", true);
        postAnnouncement(sectionId, "Material de lectura de la unidad 2", "Subimos el material de lectura obligatorio de la unidad 2.", "MATERIAL", false);
    }

    private void postAnnouncement(long sectionId, String title, String body, String category, boolean urgent) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("title", title);
        request.put("body", body);
        request.put("category", category);
        request.put("urgent", urgent);
        request.put("expiresAt", ApplicationTime.today().plusDays(30).toString());
        session.api().post(DemoPersona.TEACHER, "/subject-sections/" + sectionId + "/announcements", request);
    }

    private void seedBudgets() {
        Long directorId = jdbcTemplate.queryForObject("select id from person where username = ?", Long.class, DemoPersona.DIRECTOR);
        long enrollmentFee = createBudget("ENROLLMENT_FEE", 2026, 4, "1500000.00");
        long scholarships = createBudget("SCHOLARSHIP_INSTALLMENTS", 2026, 4, "800000.00");
        createBudget("COURSE", 2026, 4, "400000.00");
        long previous = createBudget("ENROLLMENT_FEE", 2026, 3, "1200000.00");
        addEntry(enrollmentFee, "RESERVATION", false, "600000.00", null, directorId);
        addEntry(enrollmentFee, "CONSUMPTION", false, "350000.00", null, directorId);
        addEntry(enrollmentFee, "RELEASE", false, "50000.00", null, directorId);
        addEntry(scholarships, "RESERVATION", false, "500000.00", null, directorId);
        addEntry(scholarships, "CONSUMPTION", false, "120000.00", null, directorId);
        addEntry(previous, "RESERVATION", false, "1200000.00", null, directorId);
        addEntry(previous, "CONSUMPTION", false, "1200000.00", null, directorId);
        addEntry(previous, "RESERVATION", true, "150000.00", "Excepción aprobada por Dirección para beca de ingreso", directorId);
    }

    private long createBudget(String category, int year, int quarter, String limit) {
        return session.api().post(DemoPersona.DIRECTOR, "/discount-budgets",
                Map.of("category", category, "year", year, "quarter", quarter, "limit", Map.of("amount", limit, "currency", "ARS"))).get("id").asLong();
    }

    private void addEntry(long budgetId, String type, boolean exception, String amount, String reason, long personId) {
        jdbcTemplate.update("insert into discount_budget_entry (budget_id, type, is_exception, amount, currency, reason, created_by_person_id, created_at) "
                + "values (?, ?, ?, ?, 'ARS', ?, ?, now())", budgetId, type, exception, new BigDecimal(amount), reason, personId);
    }

    private void seedInvitationWaves() {
        long institutionId = session.api().getPublic("/institutions").get(0).get("id").asLong();
        long firstBatch = createImportBatch("Ingresantes 2027 - primera tanda", institutionId, 0);
        long secondBatch = createImportBatch("Ingresantes 2027 - segunda tanda", institutionId, INCOMING_STUDENTS_PER_WAVE);
        long running = createWave("Oleada de bienvenida 2027", firstBatch);
        createWave("Oleada de ingresantes tardíos", secondBatch);
        session.api().post(DemoPersona.ADMIN, "/invitation-waves/" + running + "/start", null);
    }

    private long createWave(String name, long importBatchId) {
        Map<String, Object> wave = new LinkedHashMap<>();
        wave.put("name", name);
        wave.put("batchSize", 3);
        wave.put("intervalMinutes", 30);
        wave.put("dailyCap", 60);
        wave.put("importBatchId", importBatchId);
        return session.api().post(DemoPersona.ADMIN, "/invitation-waves", wave).get("id").asLong();
    }

    private long createImportBatch(String name, long institutionId, int offset) {
        Long directorId = jdbcTemplate.queryForObject("select id from person where username = ?", Long.class, DemoPersona.DIRECTOR);
        long batchId = jdbcTemplate.queryForObject("insert into import_batch (name, status, institution_id, created_by_person_id, created_at, committed_at) "
                + "values (?, 'COMMITTED', ?, ?, now(), now()) returning id", Long.class, name, institutionId, directorId);
        List<String> firstNames = List.of("Abril", "Bautista", "Celeste", "Dante", "Emma", "Felipe", "Guadalupe", "Hugo", "Irina", "Julián");
        for (int index = offset; index < offset + INCOMING_STUDENTS_PER_WAVE; index++) {
            String username = "ingresante" + (index + 1) + ".demo";
            Map<String, Object> request = new LinkedHashMap<>();
            request.put("nombre", firstNames.get(index));
            request.put("apellido", "Ingresante");
            request.put("email", username + "@demo.local");
            request.put("username", username);
            request.put("password", SYSTEM_PASSWORD_PLACEHOLDER);
            request.put("institutionId", institutionId);
            request.put("acceptedTerms", true);
            request.put("acceptedPrivacy", true);
            request.put("acceptedInstitutionalNotices", true);
            request.put("birthDate", "2002-03-20");
            session.api().register(request);
            String dni = String.valueOf(FIRST_INCOMING_DNI + index);
            identityCompleter.completeIfMissing(username, dni);
            long personId = jdbcTemplate.queryForObject("select id from person where username = ?", Long.class, username);
            jdbcTemplate.update("update person set password = null where id = ?", personId);
            jdbcTemplate.update("insert into import_created_entity (batch_id, entity_type, entity_id, natural_key, created_at) values (?, 'PERSONS', ?, ?, now())",
                    batchId, personId, "DNI:" + dni);
        }
        return batchId;
    }
}
