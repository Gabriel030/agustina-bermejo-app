package com.red_escuela.backend.enrollment.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.enrollment.entity.DocumentType;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.dto.CreateProspectRequest;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class ProspectGridIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TransactionTemplate transactions;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private JwtService jwtService;
    @Autowired private RoleRepository roleRepository;

    private Long institutionId;
    private Person preceptor;
    private Person administrative;
    private String token;
    private String tag;

    @BeforeEach
    void createInstitutionAndStaff() {
        tag = UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        transactions.executeWithoutResult(status -> {
            Institution institution = new Institution();
            institution.setName("Instituto de prueba");
            entityManager.persist(institution);
            institutionId = institution.getId();
            preceptor = persistPerson("PRECEPTOR", "Beatriz", "Aguirre");
            administrative = persistPerson("ADMINISTRATIVO", "Carlos", "Benitez");
            token = jwtService.generateAccessToken(preceptor);
        });
    }

    private long seed(String firstName, String stage, String source, Person assignee, Integer daysSinceContact,
                      int registeredDaysAgo) throws Exception {
        String response = mockMvc.perform(post("/prospects/by-staff").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProspectRequest(firstName, "Grid" + tag,
                                firstName.toLowerCase().replaceAll("[^a-z]", "") + "-" + tag + "@example.com", "1155550000", institutionId))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long studentId = objectMapper.readTree(response).get("id").asLong();
        jdbc.update("update prospect_follow_up set stage = ?, source = ?, assigned_person_id = ?,"
                        + " loss_reason = ? where student_id = ?", stage, source, assignee == null ? null : assignee.getId(),
                "LOST".equals(stage) ? "COST" : null, studentId);
        jdbc.update("update student set registered_at = ? where id = ?",
                LocalDateTime.now().minusDays(registeredDaysAgo), studentId);
        if (daysSinceContact != null) {
            jdbc.update("insert into person_contact_note (person_id, context, type, note, author_person_id, created_at)"
                            + " select person_id, 'ADMISSION', 'CALL', 'Llamada', ?, ? from student where id = ?",
                    preceptor.getId(), LocalDateTime.now().minusDays(daysSinceContact), studentId);
        }
        return studentId;
    }

    private void seedFiveProspects() throws Exception {
        seed("Ana", "NEW", "WEB", null, null, 40);
        seed("Bruno", "CONTACTED", "WEB", preceptor, 1, 30);
        seed("Carla", "CONTACTED", "REFERRAL", preceptor, 5, 20);
        seed("Dario", "MEETING", "SOCIAL_MEDIA", administrative, 10, 10);
        seed("Elena", "LOST", null, administrative, 20, 2);
    }

    private ResultActions listOf(String... params) throws Exception {
        return mockMvc.perform(withParams(get("/prospects"), params));
    }

    private ResultActions facetsOf(String... params) throws Exception {
        return mockMvc.perform(withParams(get("/prospects/facets"), params));
    }

    private MockHttpServletRequestBuilder withParams(MockHttpServletRequestBuilder request, String... params) {
        request.header("Authorization", "Bearer " + token);
        for (int index = 0; index + 1 < params.length; index += 2) {
            request.param(params[index], params[index + 1]);
        }
        return request;
    }

    private JsonNode json(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    private List<String> firstNames(JsonNode page) {
        List<String> names = new ArrayList<>();
        page.get("items").forEach(item -> names.add(item.get("nombre").asString()));
        return names;
    }

    private long facetCount(JsonNode facets, String column, String key, String value) {
        for (JsonNode entry : facets.get(column)) {
            JsonNode found = entry.get(key);
            if (value == null ? found == null || found.isNull() : found != null && value.equals(found.asString())) {
                return entry.get("count").asLong();
            }
        }
        throw new AssertionError("Missing facet value " + value + " in " + column);
    }

    @Test
    void columnFiltersCombineWithAndAndRepeatedValuesMeanAnyOfThem() throws Exception {
        seedFiveProspects();

        assertThat(firstNames(json(listOf("search", tag, "stages", "CONTACTED", "sort", "name,asc"))))
                .containsExactly("Bruno", "Carla");
        assertThat(firstNames(json(listOf("search", tag, "stages", "CONTACTED", "stages", "MEETING", "sort", "name,asc"))))
                .containsExactly("Bruno", "Carla", "Dario");
        assertThat(firstNames(json(listOf("search", tag, "stages", "CONTACTED", "sources", "WEB", "sort", "name,asc"))))
                .containsExactly("Bruno");
        assertThat(firstNames(json(listOf("search", tag, "assignedPersonIds", String.valueOf(administrative.getId()),
                "sort", "name,asc")))).containsExactly("Dario", "Elena");
        assertThat(firstNames(json(listOf("search", tag, "unassigned", "true", "sort", "name,asc")))).containsExactly("Ana");
        assertThat(firstNames(json(listOf("search", tag, "withoutSource", "true", "sort", "name,asc")))).containsExactly("Elena");
        assertThat(firstNames(json(listOf("search", tag, "sources", "REFERRAL", "withoutSource", "true", "sort", "name,asc"))))
                .containsExactly("Carla", "Elena");
    }

    @Test
    void legacySingleParametersStillWorkAndMergeWithTheRepeatedOnes() throws Exception {
        seedFiveProspects();

        assertThat(firstNames(json(listOf("search", tag, "stage", "CONTACTED", "sort", "name,asc"))))
                .containsExactly("Bruno", "Carla");
        assertThat(firstNames(json(listOf("search", tag, "source", "WEB", "sort", "name,asc")))).containsExactly("Ana", "Bruno");
        assertThat(firstNames(json(listOf("search", tag, "assignedPersonId", String.valueOf(preceptor.getId()),
                "sort", "name,asc")))).containsExactly("Bruno", "Carla");
        assertThat(firstNames(json(listOf("search", tag, "stage", "NEW", "stages", "LOST", "sort", "name,asc"))))
                .containsExactly("Ana", "Elena");
    }

    @Test
    void aProspectWithoutAFollowUpRowCountsAsNewWhenFilteringByStage() throws Exception {
        long studentId = seed("Fabio", "NEW", null, null, null, 1);
        jdbc.update("delete from prospect_follow_up where student_id = ?", studentId);

        assertThat(firstNames(json(listOf("search", tag, "stages", "NEW")))).containsExactly("Fabio");
        assertThat(facetCount(json(facetsOf("search", tag)), "stage", "value", "NEW")).isEqualTo(1);
    }

    @Test
    void textFiltersIgnoreAccentsAndCaseOnNameAndEmail() throws Exception {
        seed("Ángela", "NEW", null, null, null, 5);
        seed("Bruno", "NEW", null, null, null, 5);

        assertThat(firstNames(json(listOf("search", tag, "name", "ANGELA")))).containsExactly("Ángela");
        assertThat(firstNames(json(listOf("search", tag, "email", "bruno-" + tag.toUpperCase())))).containsExactly("Bruno");
        assertThat(json(listOf("search", tag, "name", "ange bruno")).get("totalElements").asLong()).isZero();
    }

    @Test
    void registeredDateRangeIsInclusiveOnBothEnds() throws Exception {
        seedFiveProspects();
        LocalDate today = LocalDate.now();

        assertThat(firstNames(json(listOf("search", tag, "registeredFrom", today.minusDays(30).toString(),
                "registeredTo", today.minusDays(10).toString(), "sort", "name,asc")))).containsExactly("Bruno", "Carla", "Dario");
        assertThat(firstNames(json(listOf("search", tag, "registeredFrom", today.minusDays(2).toString(), "sort", "name,asc"))))
                .containsExactly("Elena");
        assertThat(firstNames(json(listOf("search", tag, "registeredTo", today.minusDays(40).toString(), "sort", "name,asc"))))
                .containsExactly("Ana");
    }

    @Test
    void lastContactBucketsClassifyTheProspectsByTheAgeOfTheirLastContact() throws Exception {
        seedFiveProspects();

        assertThat(firstNames(json(listOf("search", tag, "lastContact", "NEVER")))).containsExactly("Ana");
        assertThat(firstNames(json(listOf("search", tag, "lastContact", "WITHIN_3_DAYS")))).containsExactly("Bruno");
        assertThat(firstNames(json(listOf("search", tag, "lastContact", "BETWEEN_3_AND_7_DAYS")))).containsExactly("Carla");
        assertThat(firstNames(json(listOf("search", tag, "lastContact", "OVER_7_DAYS", "sort", "name,asc"))))
                .containsExactly("Dario", "Elena");
        assertThat(json(listOf("search", tag, "lastContact", "NEVER", "lastContact", "WITHIN_3_DAYS"))
                .get("totalElements").asLong()).isEqualTo(2);
    }

    @Test
    void nextTaskBucketsFilterAndCountTheProspectsByTheirNextOpenTask() throws Exception {
        long overdue = seed("Hugo", "CONTACTED", "WEB", preceptor, 2, 3);
        long upcoming = seed("Ines", "CONTACTED", "WEB", preceptor, 2, 3);
        seed("Juan", "CONTACTED", "WEB", preceptor, 2, 3);
        addTask(overdue, LocalDate.now());
        addTask(upcoming, LocalDate.now().plusDays(4));

        assertThat(firstNames(json(listOf("search", tag, "nextTask", "TODAY")))).containsExactly("Hugo");
        assertThat(firstNames(json(listOf("search", tag, "nextTask", "UPCOMING")))).containsExactly("Ines");
        assertThat(firstNames(json(listOf("search", tag, "nextTask", "NONE")))).containsExactly("Juan");
        assertThat(json(listOf("search", tag, "nextTask", "OVERDUE")).get("totalElements").asLong()).isZero();
        JsonNode facets = json(facetsOf("search", tag, "nextTask", "NONE"));
        assertThat(facets.get("total").asLong()).isEqualTo(1);
        assertThat(facetCount(facets, "nextTask", "value", "UPCOMING")).isEqualTo(1);
    }

    @Test
    void documentationIsCompleteOnlyWhenEveryRequiredDocumentWasUploaded() throws Exception {
        long complete = seed("Kira", "CONTACTED", "WEB", preceptor, 2, 3);
        long partial = seed("Lucas", "CONTACTED", "WEB", preceptor, 2, 3);
        for (DocumentType type : DocumentType.values()) {
            addDocument(complete, type);
        }
        addDocument(partial, DocumentType.DNI_FRENTE);

        assertThat(firstNames(json(listOf("search", tag, "documentation", "COMPLETE")))).containsExactly("Kira");
        assertThat(firstNames(json(listOf("search", tag, "documentation", "INCOMPLETE")))).containsExactly("Lucas");
        JsonNode facets = json(facetsOf("search", tag, "documentation", "COMPLETE"));
        assertThat(facets.get("total").asLong()).isEqualTo(1);
        assertThat(facetCount(facets, "documentation", "value", "INCOMPLETE")).isEqualTo(1);
    }

    private void addDocument(long studentId, DocumentType type) {
        jdbc.update("insert into student_document (student_id, type, file_path, uploaded_at) values (?, ?, ?, now())",
                studentId, type.name(), "test/" + studentId + "/" + type.name());
    }

    private void addTask(long studentId, LocalDate due) throws Exception {
        mockMvc.perform(post("/prospects/{id}/tasks", studentId).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"Llamar\",\"dueDate\":\"" + due + "\"}")).andExpect(status().isCreated());
    }

    @Test
    void lastContactAndNextTaskDateAreExposedOnEachRow() throws Exception {
        long studentId = seed("Gabi", "CONTACTED", "WEB", preceptor, 2, 3);
        LocalDate due = LocalDate.now().plusDays(4);
        mockMvc.perform(post("/prospects/{id}/tasks", studentId).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"Llamar\",\"dueDate\":\"" + due + "\"}")).andExpect(status().isCreated());

        JsonNode item = json(listOf("search", tag)).get("items").get(0);

        assertThat(item.get("lastContactAt").isNull()).isFalse();
        assertThat(item.get("nextTaskDueDate").asString()).isEqualTo(due.toString());
    }

    @Test
    void sortsByEveryAllowedColumnInBothDirectionsWithNullsLast() throws Exception {
        seedFiveProspects();

        assertThat(firstNames(json(listOf("search", tag, "sort", "name,asc")))).containsExactly("Ana", "Bruno", "Carla", "Dario", "Elena");
        assertThat(firstNames(json(listOf("search", tag, "sort", "name,desc")))).containsExactly("Elena", "Dario", "Carla", "Bruno", "Ana");
        assertThat(firstNames(json(listOf("search", tag, "sort", "registeredAt,asc")))).containsExactly("Ana", "Bruno", "Carla", "Dario", "Elena");
        assertThat(firstNames(json(listOf("search", tag, "sort", "registeredAt,desc")))).containsExactly("Elena", "Dario", "Carla", "Bruno", "Ana");
        assertThat(firstNames(json(listOf("search", tag, "sort", "stage,asc")))).containsExactly("Ana", "Bruno", "Carla", "Dario", "Elena");
        assertThat(firstNames(json(listOf("search", tag, "sort", "stage,desc")))).containsExactly("Elena", "Dario", "Bruno", "Carla", "Ana");
        assertThat(firstNames(json(listOf("search", tag, "sort", "source,asc")))).containsExactly("Carla", "Dario", "Ana", "Bruno", "Elena");
        assertThat(firstNames(json(listOf("search", tag, "sort", "source,desc")))).containsExactly("Ana", "Bruno", "Dario", "Carla", "Elena");
        assertThat(firstNames(json(listOf("search", tag, "sort", "assignee,asc")))).containsExactly("Bruno", "Carla", "Dario", "Elena", "Ana");
        assertThat(firstNames(json(listOf("search", tag, "sort", "lastContactAt,desc")))).containsExactly("Bruno", "Carla", "Dario", "Elena", "Ana");
        assertThat(firstNames(json(listOf("search", tag, "sort", "lastContactAt,asc")))).containsExactly("Elena", "Dario", "Carla", "Bruno", "Ana");
        assertThat(firstNames(json(listOf("search", tag, "sort", "email,asc")))).containsExactly("Ana", "Bruno", "Carla", "Dario", "Elena");
        assertThat(firstNames(json(listOf("search", tag, "sort", "nextTaskDueDate,asc"))).size()).isEqualTo(5);
        assertThat(firstNames(json(listOf("search", tag)))).containsExactly("Ana", "Bruno", "Carla", "Dario", "Elena");
    }

    @Test
    void anUnknownSortColumnOrDirectionIsRejectedWithACatalogError() throws Exception {
        listOf("sort", "password,asc").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROSPECT_LIST_SORT_INVALID"));
        listOf("sort", "name,sideways").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROSPECT_LIST_SORT_INVALID"));
        listOf("sort", "name,asc,extra").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROSPECT_LIST_SORT_INVALID"));
    }

    @Test
    void pagingKeepsTheFiltersAndTheOrderAndTheTotalDoesNotChange() throws Exception {
        seedFiveProspects();
        List<String> everyone = new ArrayList<>();
        for (int page = 0; page < 3; page++) {
            JsonNode result = json(listOf("search", tag, "stages", "CONTACTED", "stages", "MEETING", "stages", "NEW",
                    "sort", "registeredAt,desc", "page", String.valueOf(page), "size", "2"));
            assertThat(result.get("totalElements").asLong()).isEqualTo(4);
            everyone.addAll(firstNames(result));
        }
        assertThat(everyone).containsExactly("Dario", "Carla", "Bruno", "Ana");
    }

    @Test
    void facetsExcludeTheirOwnFilterButApplyTheOthersAndTheirCountsMatchTheList() throws Exception {
        seedFiveProspects();

        JsonNode unfiltered = json(facetsOf("search", tag));
        assertThat(unfiltered.get("total").asLong()).isEqualTo(5);
        assertThat(facetCount(unfiltered, "stage", "value", "CONTACTED")).isEqualTo(2);
        assertThat(facetCount(unfiltered, "source", "value", "WEB")).isEqualTo(2);
        assertThat(facetCount(unfiltered, "source", "value", null)).isEqualTo(1);
        assertThat(facetCount(unfiltered, "assignee", "personId", String.valueOf(preceptor.getId()))).isEqualTo(2);
        assertThat(facetCount(unfiltered, "assignee", "personId", null)).isEqualTo(1);
        assertThat(facetCount(unfiltered, "lastContact", "value", "NEVER")).isEqualTo(1);

        JsonNode byStage = json(facetsOf("search", tag, "stages", "CONTACTED"));
        assertThat(byStage.get("total").asLong()).isEqualTo(2);
        assertThat(facetCount(byStage, "stage", "value", "MEETING")).isEqualTo(1);
        assertThat(facetCount(byStage, "stage", "value", "CONTACTED")).isEqualTo(2);
        assertThat(facetCount(byStage, "source", "value", "WEB")).isEqualTo(1);
        assertThat(facetCount(byStage, "source", "value", "SOCIAL_MEDIA")).isZero();
        assertThat(byStage.get("assignee").toString()).doesNotContain("\"personId\":" + administrative.getId());
    }

    @Test
    void everyFacetCountEqualsTheTotalOfTheListFilteredByThatValueAndTheSameOtherFilters() throws Exception {
        seedFiveProspects();
        String[] others = {"search", tag, "registeredFrom", LocalDate.now().minusDays(35).toString()};

        JsonNode facets = json(facetsOf(others));
        assertThat(facets.get("total").asLong()).isEqualTo(json(listOf(others)).get("totalElements").asLong());
        for (JsonNode entry : facets.get("stage")) {
            assertThat(entry.get("count").asLong()).as(entry.get("value").asString())
                    .isEqualTo(totalWith(others, "stages", entry.get("value").asString()));
        }
        for (JsonNode entry : facets.get("source")) {
            long expected = entry.get("value") == null || entry.get("value").isNull()
                    ? totalWith(others, "withoutSource", "true") : totalWith(others, "sources", entry.get("value").asString());
            assertThat(entry.get("count").asLong()).isEqualTo(expected);
        }
        for (JsonNode entry : facets.get("assignee")) {
            long expected = entry.get("personId") == null || entry.get("personId").isNull()
                    ? totalWith(others, "unassigned", "true")
                    : totalWith(others, "assignedPersonIds", entry.get("personId").asString());
            assertThat(entry.get("count").asLong()).isEqualTo(expected);
        }
        for (JsonNode entry : facets.get("lastContact")) {
            assertThat(entry.get("count").asLong()).as(entry.get("value").asString())
                    .isEqualTo(totalWith(others, "lastContact", entry.get("value").asString()));
        }
    }

    private long totalWith(String[] others, String key, String value) throws Exception {
        String[] params = java.util.Arrays.copyOf(others, others.length + 2);
        params[others.length] = key;
        params[others.length + 1] = value;
        return json(listOf(params)).get("totalElements").asLong();
    }

    @Test
    void facetsMatchTheSummaryCountersOverTheWholeFunnel() throws Exception {
        seedFiveProspects();

        JsonNode summary = json(mockMvc.perform(get("/prospects/summary").header("Authorization", "Bearer " + token)));
        JsonNode facets = json(facetsOf());

        assertThat(facets.get("total").asLong()).isEqualTo(summary.get("total").asLong());
        for (JsonNode stage : summary.get("byStage")) {
            assertThat(facetCount(facets, "stage", "value", stage.get("stage").asString())).isEqualTo(stage.get("total").asLong());
        }
        for (JsonNode source : summary.get("bySource")) {
            String value = source.get("source") == null || source.get("source").isNull() ? null : source.get("source").asString();
            assertThat(facetCount(facets, "source", "value", value)).isEqualTo(source.get("total").asLong());
        }
        for (JsonNode assignee : summary.get("byAssignee")) {
            assertThat(facetCount(facets, "assignee", "personId", assignee.get("personId").asString()))
                    .isEqualTo(assignee.get("total").asLong());
        }
    }

    @Test
    void assigneeFacetSupportsSearchingByNameAndReportsTruncation() throws Exception {
        seedFiveProspects();

        JsonNode searched = json(facetsOf("search", tag, "assigneeQuery", "benitez"));
        assertThat(searched.get("assignee").size()).isEqualTo(1);
        assertThat(searched.get("assignee").get(0).get("personId").asLong()).isEqualTo(administrative.getId());
        assertThat(searched.get("assigneeTruncated").asBoolean()).isFalse();

        JsonNode limited = json(facetsOf("search", tag, "limit", "1"));
        assertThat(limited.get("assigneeTruncated").asBoolean()).isTrue();
        assertThat(limited.get("assignee").size()).isEqualTo(2);
    }

    @Test
    void aSelectedAssigneeWithNoMatchesStillAppearsInItsFacetWithZero() throws Exception {
        seedFiveProspects();

        JsonNode facets = json(facetsOf("search", tag, "stages", "NEW", "assignedPersonIds", String.valueOf(preceptor.getId())));

        assertThat(facetCount(facets, "assignee", "personId", String.valueOf(preceptor.getId()))).isZero();
    }

    @Test
    void facetsAndListRequireTheReadPermission() throws Exception {
        String studentToken = jwtService.generateAccessToken(transactions.execute(status -> persistPerson("ALUMNO", "Zoe", "Ruiz")));

        mockMvc.perform(get("/prospects/facets").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/prospect-tasks/mine/facets").header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    private long task(long studentId, String description, LocalDate due) throws Exception {
        String response = mockMvc.perform(post("/prospects/{id}/tasks", studentId).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"" + description + "\",\"dueDate\":\"" + due + "\"}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private void seedTasks() throws Exception {
        long ana = seed("Ana", "NEW", null, null, null, 5);
        long bruno = seed("Bruno", "NEW", null, null, null, 5);
        LocalDate today = LocalDate.now();
        task(ana, "Zeta " + tag + " llamar", today.minusDays(2));
        task(ana, "Alfa " + tag + " enviar plan", today);
        task(bruno, "Mate " + tag + " confirmar", today.plusDays(3));
        task(bruno, "Beta " + tag + " cerrar", today.minusDays(1));
    }

    private ResultActions myTasks(String... params) throws Exception {
        return mockMvc.perform(withParams(get("/prospect-tasks/mine"), params));
    }

    private List<String> descriptions(JsonNode page) {
        List<String> found = new ArrayList<>();
        page.get("items").forEach(item -> found.add(item.get("description").asString().split(" ")[0]));
        return found;
    }

    @Test
    void myTasksFilterByDueBucketsDescriptionProspectNameAndDateRange() throws Exception {
        seedTasks();
        LocalDate today = LocalDate.now();

        assertThat(descriptions(json(myTasks("search", tag)))).containsExactly("Zeta", "Beta", "Alfa", "Mate");
        assertThat(descriptions(json(myTasks("search", tag, "due", "OVERDUE", "due", "TODAY", "sort", "description,asc"))))
                .containsExactly("Alfa", "Beta", "Zeta");
        assertThat(descriptions(json(myTasks("search", tag, "filter", "UPCOMING")))).containsExactly("Mate");
        assertThat(descriptions(json(myTasks("description", "cerrar", "search", tag))))
                .containsExactly("Beta");
        assertThat(descriptions(json(myTasks("search", tag, "prospectName", "bruno", "sort", "description,asc"))))
                .containsExactly("Beta", "Mate");
        assertThat(descriptions(json(myTasks("search", tag, "dueFrom", today.minusDays(1).toString(),
                "dueTo", today.toString(), "sort", "description,asc")))).containsExactly("Alfa", "Beta");
    }

    @Test
    void myTasksSortByEveryAllowedColumnAndRejectTheRest() throws Exception {
        seedTasks();

        assertThat(descriptions(json(myTasks("search", tag, "sort", "dueDate,desc")))).containsExactly("Mate", "Alfa", "Beta", "Zeta");
        assertThat(descriptions(json(myTasks("search", tag, "sort", "description,desc")))).containsExactly("Zeta", "Mate", "Beta", "Alfa");
        assertThat(descriptions(json(myTasks("search", tag, "sort", "prospectName,asc"))).size()).isEqualTo(4);
        assertThat(descriptions(json(myTasks("search", tag, "sort", "createdAt,asc")))).containsExactly("Zeta", "Alfa", "Mate", "Beta");
        myTasks("sort", "status,asc").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROSPECT_LIST_SORT_INVALID"));
    }

    @Test
    void myTasksPagingKeepsFiltersAndOrder() throws Exception {
        seedTasks();
        List<String> all = new ArrayList<>();
        for (int page = 0; page < 2; page++) {
            JsonNode result = json(myTasks("search", tag, "due", "OVERDUE", "due", "TODAY", "due", "UPCOMING",
                    "sort", "description,asc", "page", String.valueOf(page), "size", "3"));
            assertThat(result.get("totalElements").asLong()).isEqualTo(4);
            all.addAll(descriptions(result));
        }
        assertThat(all).containsExactly("Alfa", "Beta", "Mate", "Zeta");
    }

    @Test
    void myTaskFacetsCountTheDueBucketsExcludingTheirOwnFilterAndMatchTheList() throws Exception {
        seedTasks();

        JsonNode facets = json(mockMvc.perform(withParams(get("/prospect-tasks/mine/facets"), "search", tag, "due", "TODAY")));

        assertThat(facets.get("total").asLong()).isEqualTo(1);
        assertThat(facetCount(facets, "due", "value", "OVERDUE")).isEqualTo(2);
        assertThat(facetCount(facets, "due", "value", "TODAY")).isEqualTo(1);
        assertThat(facetCount(facets, "due", "value", "UPCOMING")).isEqualTo(1);
        for (String bucket : List.of("OVERDUE", "TODAY", "UPCOMING")) {
            assertThat(facetCount(facets, "due", "value", bucket))
                    .isEqualTo(json(myTasks("search", tag, "due", bucket)).get("totalElements").asLong());
        }

        JsonNode narrowed = json(mockMvc.perform(withParams(get("/prospect-tasks/mine/facets"), "search", tag, "prospectName", "bruno")));
        assertThat(narrowed.get("total").asLong()).isEqualTo(2);
        assertThat(facetCount(narrowed, "due", "value", "OVERDUE")).isEqualTo(1);
        assertThat(facetCount(narrowed, "due", "value", "TODAY")).isZero();
    }

    @Test
    void myTasksOnlyShowTheOnesOfTheCallerAndFacetsDoNotLeakOthers() throws Exception {
        seedTasks();
        String otherToken = jwtService.generateAccessToken(administrative);

        JsonNode facets = json(mockMvc.perform(get("/prospect-tasks/mine/facets").header("Authorization", "Bearer " + otherToken)
                .param("search", tag)));

        assertThat(facets.get("total").asLong()).isZero();
    }

    private Person persistPerson(String roleName, String firstName, String lastName) {
        Address address = new Address();
        entityManager.persist(address);
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Person person = new Person();
        person.setUsername(roleName.toLowerCase() + suffix);
        person.setDni(Long.toString(Math.abs((long) suffix.hashCode())));
        person.setName(firstName);
        person.setLastname(lastName);
        person.setEmail(roleName.toLowerCase() + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        return person;
    }
}
