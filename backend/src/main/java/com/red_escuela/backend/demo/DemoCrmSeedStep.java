package com.red_escuela.backend.demo;

import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("demo")
public class DemoCrmSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 80;

    private static final String ALUMNO = "alumno.demo";
    private static final List<String> SESSION_ATTENDEES = List.of(ALUMNO, "alumno.egreso.demo", "alumno.cursos.demo", DemoPersona.TEACHER);
    private static final String PRECEPTOR = "preceptor.demo";
    private static final List<Lead> LEADS = List.of(
            new Lead("Lucía", "Benedetti", "41200101", "CALL", "WEB", "CONTACTED", null, DemoPersona.ADMIN, 1),
            new Lead("Matías", "Quiroga", "41200102", "MESSAGE", "INFORMATIVE_SESSION", "MEETING", null, PRECEPTOR, 2),
            new Lead("Carolina", "Arce", "41200103", "VISIT", "SOCIAL_MEDIA", "DOCUMENTATION", null, DemoPersona.ADMIN, 3),
            new Lead("Federico", "Salas", "41200104", "CALL", "REFERRAL", "APPLICATION_SUBMITTED", null, DemoPersona.ADMIN, 4),
            new Lead("Natalia", "Bustos", "41200105", "NOTE", "WALK_IN", "APPLICATION_SUBMITTED", null, PRECEPTOR, 5),
            new Lead("Rodrigo", "Maidana", "41200106", "CALL", "WEB", "LOST", "COST", null, 6),
            new Lead("Eliana", "Correa", "41200107", "MESSAGE", "OTHER", "NEW", null, null, 7),
            new Lead("Aldana", "Pereyra", "41200108", "MESSAGE", "SOCIAL_MEDIA", "NEW", null, null, 8),
            new Lead("Benjamín", "Orlando", "41200109", "NOTE", "WEB", "NEW", null, null, 9),
            new Lead("Cecilia", "Marchetti", "41200110", "MESSAGE", "OTHER", "CONTACTED", null, DemoPersona.ADMIN, 10),
            new Lead("Esteban", "Lombardi", "41200111", "VISIT", "INFORMATIVE_SESSION", "MEETING", null, DemoPersona.ADMIN, 11),
            new Lead("Fiorella", "Dutto", "41200112", "CALL", "SOCIAL_MEDIA", "MEETING", null, PRECEPTOR, 12),
            new Lead("Gael", "Montiel", "41200113", "CALL", "WEB", "DOCUMENTATION", null, DemoPersona.ADMIN, 13),
            new Lead("Ismael", "Troncoso", "41200114", "VISIT", "INFORMATIVE_SESSION", "APPLICATION_SUBMITTED", null, null, 14),
            new Lead("Mauro", "Cisneros", "41200115", "CALL", "WEB", "LOST", "NO_RESPONSE", null, 15),
            new Lead("Nair", "Quevedo", "41200116", "MESSAGE", "REFERRAL", "LOST", "OTHER_INSTITUTION", null, 16));

    private record Lead(String firstName, String lastName, String dni, String contactType, String source, String stage,
                        String lossReason, String owner, int index) {}

    private final DemoSeedSession session;
    private final JdbcTemplate jdbcTemplate;

    public DemoCrmSeedStep(DemoSeedSession session, JdbcTemplate jdbcTemplate) {
        this.session = session;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "reuniones informativas e interesados";
    }

    @Override
    public void seed(DemoDataset dataset) {
        seedInformativeSessions();
        List<String> programNames = dataset.programs().stream().map(DemoCatalog.ProgramSpec::name).toList();
        for (String name : programNames) {
            session.api().put(DemoPersona.DIRECTOR, "/programs/" + session.programIdsByName().get(name) + "/catalog-visibility",
                    Map.of("visible", true, "area", "SOCIAL_SCIENCES"));
        }
        long institutionId = session.api().getPublic("/institutions").get(0).get("id").asLong();
        for (Lead lead : LEADS) {
            seedLead(lead, institutionId, session.programIdsByName().get(programNames.get(lead.index() % programNames.size())));
        }
    }

    private void seedInformativeSessions() {
        LocalDateTime base = ApplicationTime.today().atTime(18, 30);
        long onlineId = createSession("Charla informativa online: carreras de Educación", base.plusDays(7), "ONLINE", 80);
        long inPersonId = createSession("Jornada de puertas abiertas en sede central", base.plusDays(12), "IN_PERSON", 40);
        long cancelledId = createSession("Charla informativa: Tecnicaturas Superiores", base.plusDays(3), "ONLINE", 60);
        createSession("Reunión informativa para ingresantes 2027", base.plusDays(25), "IN_PERSON", 30);
        for (String attendee : SESSION_ATTENDEES) {
            session.api().post(attendee, "/informative-sessions/" + onlineId + "/register", null);
        }
        session.api().post(ALUMNO, "/informative-sessions/" + inPersonId + "/register", null);
        session.api().post("alumno.egreso.demo", "/informative-sessions/" + inPersonId + "/register", null);
        session.api().post("alumno.cursos.demo", "/informative-sessions/" + cancelledId + "/register", null);
        session.api().post(DemoPersona.DIRECTOR, "/informative-sessions/" + cancelledId + "/cancel", null);
    }

    private long createSession(String title, LocalDateTime scheduledAt, String modality, int capacity) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("title", title);
        body.put("scheduledAt", scheduledAt.toString());
        body.put("modality", modality);
        if ("ONLINE".equals(modality)) {
            body.put("meetingUrl", "https://meet.example.org/demo-" + Math.abs(title.hashCode()));
        } else {
            body.put("location", "Sede central, Aula Magna");
        }
        body.put("capacity", capacity);
        return session.api().post("preceptor.demo", "/informative-sessions", body).get("id").asLong();
    }

    private void seedLead(Lead lead, long institutionId, long programId) {
        String actor = lead.index() % 2 == 0 ? PRECEPTOR : DemoPersona.ADMIN;
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("nombre", lead.firstName());
        request.put("apellido", lead.lastName());
        request.put("email", (lead.firstName() + "." + lead.lastName()).toLowerCase(java.util.Locale.ROOT)
                .replace("í", "i").replace("á", "a").replace("é", "e") + "@interesados.demo.local");
        request.put("telefono", "+54 11 5555-01" + String.format("%02d", lead.index()));
        request.put("institutionId", institutionId);
        long prospectId = session.api().post(actor, "/prospects/by-staff", request).get("id").asLong();
        session.api().put(actor, "/prospects/" + prospectId, Map.of("dni", lead.dni(), "documentType", "DNI", "birthDate", "1998-04-12"));
        session.api().post(actor, "/prospects/" + prospectId + "/contacts",
                Map.of("type", lead.contactType(), "note", "Primer contacto: consulta por la carrera y los horarios de cursada."));
        session.api().post(actor, "/prospects/" + prospectId + "/contacts",
                Map.of("type", "NOTE", "note", "Se le envió el plan de estudios y el detalle de aranceles."));
        LocalDate today = ApplicationTime.today();
        session.api().post(actor, "/prospects/" + prospectId + "/tasks",
                Map.of("description", "Llamar para confirmar interés en la inscripción", "dueDate", today.plusDays(lead.index()).toString()));
        long overdueTaskId = session.api().post(actor, "/prospects/" + prospectId + "/tasks",
                Map.of("description", "Enviar documentación requerida por mail", "dueDate", today.minusDays(lead.index()).toString())).get("id").asLong();
        if (lead.index() % 3 == 0) {
            session.api().post(actor, "/prospect-tasks/" + overdueTaskId + "/completion", null);
        }
        if ("APPLICATION_SUBMITTED".equals(lead.stage())) {
            long cohortId = jdbcTemplate.queryForObject("select id from program_cohort where program_id = ? order by id limit 1", Long.class, programId);
            JsonNode application = session.api().post(actor, "/prospects/" + prospectId + "/applications", Map.of("programId", programId, "cohortId", cohortId));
            if (lead.index() == 5) {
                session.api().post("preceptor.demo", "/program-enrollment-applications/" + application.get("applicationId").asLong() + "/reject",
                        Map.of("reason", "Documentación incompleta: falta el analítico del secundario."));
            }
            changeFollowUp(actor, prospectId, lead, null);
            return;
        }
        changeFollowUp(actor, prospectId, lead, lead.stage());
    }

    private void changeFollowUp(String actor, long prospectId, Lead lead, String stage) {
        JsonNode current = session.api().get(actor, "/prospects/" + prospectId + "/follow-up");
        Map<String, Object> change = new LinkedHashMap<>();
        change.put("stage", stage == null ? current.get("stage").asString() : stage);
        change.put("source", lead.source());
        if (lead.owner() != null) {
            change.put("assignedPersonId", personIdOf(lead.owner()));
        }
        if (lead.lossReason() != null) {
            change.put("lossReason", lead.lossReason());
        }
        change.put("version", current.get("version").asLong());
        session.api().put(actor, "/prospects/" + prospectId + "/follow-up", change);
    }

    private long personIdOf(String username) {
        return jdbcTemplate.queryForObject("select id from person where username = ?", Long.class, username);
    }
}
