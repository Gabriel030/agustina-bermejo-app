package com.red_escuela.backend.shared.event;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EventDeadLetterReplayIT extends AbstractIntegrationTest {

    private static final String LISTENER = "com.red_escuela.backend.notification.SomeListener.handle(java.lang.Object)";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private MeterRegistry meterRegistry;
    @Autowired
    private EventPublicationMetrics eventPublicationMetrics;

    private String adminToken;
    private String directorToken;

    @BeforeEach
    void createUsers() {
        adminToken = jwtService.generateAccessToken(persistPerson("PLATFORM_ADMIN"));
        directorToken = jwtService.generateAccessToken(persistPerson("DIRECTOR"));
    }

    @Test
    void replayPutsTheEventBackAsPendingForTheResubmissionJobAndAuditsIt() throws Exception {
        UUID id = insertDeadLetter();

        replay(id, adminToken, "Se corrigio el listener").andExpect(status().isOk())
                .andExpect(jsonPath("$.publicationId").value(id.toString()))
                .andExpect(jsonPath("$.attempts").value(100));

        assertThat(jdbcTemplate.queryForObject("select count(*) from event_publication_dead_letter where publication_id = ?", Integer.class, id)).isZero();
        assertThat(jdbcTemplate.queryForMap("select listener_id, status, completion_date from event_publication where id = ?", id))
                .containsEntry("listener_id", LISTENER).containsEntry("status", "PUBLISHED").containsEntry("completion_date", null);
        new EventPublicationAttemptLedger(jdbcTemplate, 100).countAttemptsOfPendingPublications();
        assertThat(jdbcTemplate.queryForObject("select attempts from event_publication_attempt where publication_id = ?", Integer.class, id)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForMap("select action, entity_type, reason from audit_log where action = 'EVENT_DEAD_LETTER_REPLAYED'"))
                .containsEntry("entity_type", "EVENT_PUBLICATION").containsEntry("reason", "Se corrigio el listener");
        assertThat(jdbcTemplate.queryForObject("select actor_person_id is not null and before_value = ? from audit_log where action = 'EVENT_DEAD_LETTER_REPLAYED'",
                Boolean.class, id.toString())).isTrue();
    }

    @Test
    void replayWithoutReasonOrWithAReasonOutOfRangeIsRejectedAndTheEventStaysInDeadLetter() throws Exception {
        UUID id = insertDeadLetter();

        mockMvc.perform(post("/platform/event-dead-letters/" + id + "/replay").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        replay(id, adminToken, "    ").andExpect(status().isBadRequest());
        replay(id, adminToken, "corto").andExpect(status().isOk());
        UUID other = insertDeadLetter();
        replay(other, adminToken, "x".repeat(501)).andExpect(status().isBadRequest());

        assertThat(jdbcTemplate.queryForObject("select count(*) from event_publication_dead_letter where publication_id = ?", Integer.class, other)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("select count(*) from event_publication where id = ?", Integer.class, other)).isZero();
    }

    @Test
    void replayIsForbiddenForTheDirectorAndUnauthorizedWithoutToken() throws Exception {
        UUID id = insertDeadLetter();

        replay(id, directorToken, "Motivo suficiente").andExpect(status().isForbidden());
        mockMvc.perform(post("/platform/event-dead-letters/" + id + "/replay")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Motivo suficiente\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/platform/event-dead-letters").header("Authorization", "Bearer " + directorToken)).andExpect(status().isForbidden());

        assertThat(jdbcTemplate.queryForObject("select count(*) from event_publication_dead_letter where publication_id = ?", Integer.class, id)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'EVENT_DEAD_LETTER_REPLAYED'", Integer.class)).isZero();
    }

    @Test
    void replayingAnUnknownEventIsNotFoundAndTheListShowsTheDeadLetters() throws Exception {
        UUID id = insertDeadLetter();

        replay(UUID.randomUUID(), adminToken, "Motivo suficiente").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("EVENT_DEAD_LETTER_NOT_FOUND"));
        mockMvc.perform(get("/platform/event-dead-letters").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].publicationId").value(id.toString()))
                .andExpect(jsonPath("$[0].listenerId").value(LISTENER));
    }

    @Test
    void deadLetterGaugeCountsTheRowsInTheDeadLetterTable() {
        eventPublicationMetrics.registerGauges();
        long before = (long) meterRegistry.get("modulith.events.dead.letter").gauge().value();

        insertDeadLetter();
        insertDeadLetter();

        assertThat((long) meterRegistry.get("modulith.events.dead.letter").gauge().value()).isEqualTo(before + 2);
    }

    private org.springframework.test.web.servlet.ResultActions replay(UUID id, String token, String reason) throws Exception {
        return mockMvc.perform(post("/platform/event-dead-letters/" + id + "/replay").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"" + reason + "\"}"));
    }

    private UUID insertDeadLetter() {
        UUID id = UUID.randomUUID();
        jdbcTemplate.update("insert into event_publication_dead_letter (publication_id, listener_id, event_type, serialized_event, publication_date, attempts, dead_lettered_at) "
                + "values (?, ?, 'Probe', '{}', now() - interval '2 days', 100, now())", id, LISTENER);
        return id;
    }

    private Person persistPerson(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername(roleName.toLowerCase() + "." + suffix);
        person.setEmail(roleName.toLowerCase() + "." + suffix + "@example.com");
        person.setName("Nombre");
        person.setLastname("Apellido");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
