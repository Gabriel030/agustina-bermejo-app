package com.red_escuela.backend.enrollment.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class ProspectContactGridIT extends AbstractIntegrationTest {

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

    private long prospect(String firstName) throws Exception {
        String response = mockMvc.perform(post("/prospects/by-staff").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProspectRequest(firstName, "Contact" + tag,
                                firstName.toLowerCase().replaceAll("[^a-z]", "") + "-" + tag + "@example.com", "1155550000",
                                institutionId))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private void note(long studentId, String type, String text, Person author, int daysAgo, String context) {
        jdbc.update("insert into person_contact_note (person_id, context, type, note, author_person_id, created_at)"
                        + " select person_id, ?, ?, ?, ?, ? from student where id = ?", context, type, text,
                author == null ? null : author.getId(), LocalDateTime.now().minusDays(daysAgo), studentId);
    }

    private void seedContacts() throws Exception {
        long ana = prospect("Ana");
        long bruno = prospect("Bruno");
        long carla = prospect("Carla");
        note(ana, "CALL", "Consultó por becas " + tag, preceptor, 1, "ADMISSION");
        note(ana, "MESSAGE", "Envió el título " + tag, administrative, 3, "ADMISSION");
        note(bruno, "CALL", "Pidió horarios " + tag, preceptor, 5, "ADMISSION");
        note(bruno, "VISIT", "Vino a ver las aulas " + tag, administrative, 8, "ADMISSION");
        note(carla, "NOTE", "Solicitud aprobada " + tag, null, 10, "ADMISSION");
        note(carla, "CALL", "Confirmó reunión " + tag, preceptor, 12, "ADMISSION");
    }

    private ResultActions listOf(String... params) throws Exception {
        return mockMvc.perform(withParams(get("/prospect-contacts"), params));
    }

    private ResultActions facetsOf(String... params) throws Exception {
        return mockMvc.perform(withParams(get("/prospect-contacts/facets"), params));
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

    private List<String> notes(JsonNode page) {
        List<String> notes = new ArrayList<>();
        page.get("items").forEach(item -> notes.add(item.get("note").asString().replace(" " + tag, "")));
        return notes;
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
    void defaultOrderIsNewestFirstAndEveryRowCarriesProspectAndAuthor() throws Exception {
        seedContacts();

        JsonNode page = json(listOf("search", tag));

        assertThat(page.get("totalElements").asLong()).isEqualTo(6);
        assertThat(notes(page)).containsExactly("Consultó por becas", "Envió el título", "Pidió horarios",
                "Vino a ver las aulas", "Solicitud aprobada", "Confirmó reunión");
        JsonNode first = page.get("items").get(0);
        assertThat(first.get("prospectName").asString()).contains("Ana");
        assertThat(first.get("authorName").asString()).contains("Beatriz");
        assertThat(first.get("studentId").asLong()).isPositive();
        assertThat(first.get("type").asString()).isEqualTo("CALL");
    }

    @Test
    void systemNotesHaveNoAuthorAndCanBeFilteredAsSystem() throws Exception {
        seedContacts();

        JsonNode system = json(listOf("search", tag, "systemAuthored", "true"));

        assertThat(notes(system)).containsExactly("Solicitud aprobada");
        JsonNode item = system.get("items").get(0);
        assertThat(item.get("authorPersonId") == null || item.get("authorPersonId").isNull()).isTrue();
        assertThat(item.get("authorName") == null || item.get("authorName").isNull()).isTrue();
        assertThat(notes(json(listOf("search", tag, "systemAuthored", "true", "authorPersonIds",
                String.valueOf(administrative.getId()))))).containsExactly("Envió el título", "Vino a ver las aulas",
                "Solicitud aprobada");
    }

    @Test
    void columnFiltersCombineWithAndAndRepeatedValuesMeanAnyOfThem() throws Exception {
        seedContacts();

        assertThat(notes(json(listOf("search", tag, "types", "CALL")))).containsExactly("Consultó por becas",
                "Pidió horarios", "Confirmó reunión");
        assertThat(notes(json(listOf("search", tag, "types", "CALL", "types", "VISIT", "authorPersonIds",
                String.valueOf(preceptor.getId()))))).containsExactly("Consultó por becas", "Pidió horarios",
                "Confirmó reunión");
        assertThat(notes(json(listOf("search", tag, "prospectName", "bruno")))).containsExactly("Pidió horarios",
                "Vino a ver las aulas");
        assertThat(notes(json(listOf("search", tag, "note", "AULAS")))).containsExactly("Vino a ver las aulas");
        assertThat(notes(json(listOf("search", tag, "types", "CALL", "prospectName", "carla")))).containsExactly(
                "Confirmó reunión");
    }

    @Test
    void searchMatchesProspectNameOrNoteWithoutAccentsOrCase() throws Exception {
        seedContacts();

        assertThat(notes(json(listOf("search", "confirmo REUNION " + tag)))).containsExactly("Confirmó reunión");
        assertThat(notes(json(listOf("search", "ana " + tag)))).containsExactly("Consultó por becas", "Envió el título");
    }

    @Test
    void dateRangeIsInclusiveOnBothEnds() throws Exception {
        seedContacts();
        LocalDate from = LocalDate.now().minusDays(8);
        LocalDate to = LocalDate.now().minusDays(3);

        assertThat(notes(json(listOf("search", tag, "createdFrom", from.toString(), "createdTo", to.toString()))))
                .containsExactly("Envió el título", "Pidió horarios", "Vino a ver las aulas");
        assertThat(notes(json(listOf("search", tag, "createdFrom", to.toString())))).containsExactly("Consultó por becas",
                "Envió el título");
    }

    @Test
    void everyAllowedSortColumnOrdersTheRows() throws Exception {
        seedContacts();

        assertThat(notes(json(listOf("search", tag, "sort", "createdAt,asc")))).containsExactly("Confirmó reunión",
                "Solicitud aprobada", "Vino a ver las aulas", "Pidió horarios", "Envió el título", "Consultó por becas");
        assertThat(notes(json(listOf("search", tag, "sort", "note,asc")))).containsExactly("Confirmó reunión",
                "Consultó por becas", "Envió el título", "Pidió horarios", "Solicitud aprobada", "Vino a ver las aulas");
        assertThat(notes(json(listOf("search", tag, "sort", "prospectName,desc"))).subList(0, 2)).containsExactly(
                "Solicitud aprobada", "Confirmó reunión");
        assertThat(notes(json(listOf("search", tag, "sort", "type,asc"))).get(0)).isIn("Consultó por becas",
                "Pidió horarios", "Confirmó reunión");
        assertThat(notes(json(listOf("search", tag, "sort", "author,asc"))).get(0)).isEqualTo("Consultó por becas");
        assertThat(notes(json(listOf("search", tag, "sort", "author,desc"))).get(0)).isEqualTo("Envió el título");
        assertThat(notes(json(listOf("search", tag, "sort", "author,desc"))).get(5)).isEqualTo("Solicitud aprobada");
    }

    @Test
    void anUnknownSortColumnOrDirectionIsRejectedWithACatalogError() throws Exception {
        listOf("sort", "password,asc").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROSPECT_LIST_SORT_INVALID"));
        listOf("sort", "createdAt,sideways").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROSPECT_LIST_SORT_INVALID"));
        listOf("sort", "createdAt,asc,extra").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROSPECT_LIST_SORT_INVALID"));
    }

    @Test
    void pagingKeepsTheFiltersAndTheOrderAndTheTotalDoesNotChange() throws Exception {
        seedContacts();

        JsonNode first = json(listOf("search", tag, "types", "CALL", "types", "MESSAGE", "sort", "createdAt,asc", "size",
                "2", "page", "0"));
        JsonNode second = json(listOf("search", tag, "types", "CALL", "types", "MESSAGE", "sort", "createdAt,asc", "size",
                "2", "page", "1"));
        JsonNode third = json(listOf("search", tag, "types", "CALL", "types", "MESSAGE", "sort", "createdAt,asc", "size",
                "2", "page", "2"));

        assertThat(notes(first)).containsExactly("Confirmó reunión", "Pidió horarios");
        assertThat(notes(second)).containsExactly("Envió el título", "Consultó por becas");
        assertThat(third.get("items")).isEmpty();
        assertThat(first.get("totalElements").asLong()).isEqualTo(4);
        assertThat(second.get("totalElements").asLong()).isEqualTo(4);
    }

    @Test
    void onlyAdmissionContactsOfProspectsInTheFunnelAreListed() throws Exception {
        long ana = prospect("Ana");
        long bruno = prospect("Bruno");
        long carla = prospect("Carla");
        note(ana, "CALL", "Admisión " + tag, preceptor, 1, "ADMISSION");
        note(ana, "CALL", "Retención " + tag, preceptor, 1, "RETENTION");
        note(bruno, "CALL", "Confirmado fuera " + tag, preceptor, 1, "ADMISSION");
        note(carla, "CALL", "Solicitud enviada " + tag, preceptor, 1, "ADMISSION");
        jdbc.update("update student set onboarding_status = 'CONFIRMADO' where id in (?, ?)", bruno, carla);
        jdbc.update("update prospect_follow_up set stage = 'APPLICATION_SUBMITTED' where student_id = ?", carla);

        assertThat(notes(json(listOf("search", tag, "sort", "prospectName,asc")))).containsExactly("Admisión",
                "Solicitud enviada");
    }

    @Test
    void typeFacetCountsRespectOtherFiltersButNotItsOwn() throws Exception {
        seedContacts();

        JsonNode unfiltered = json(facetsOf("search", tag));
        JsonNode byPreceptor = json(facetsOf("search", tag, "authorPersonIds", String.valueOf(preceptor.getId())));
        JsonNode typeAndAuthor = json(facetsOf("search", tag, "types", "VISIT", "authorPersonIds",
                String.valueOf(preceptor.getId())));

        assertThat(unfiltered.get("total").asLong()).isEqualTo(6);
        assertThat(facetCount(unfiltered, "type", "value", "CALL")).isEqualTo(3);
        assertThat(facetCount(unfiltered, "type", "value", "NOTE")).isEqualTo(1);
        assertThat(facetCount(byPreceptor, "type", "value", "CALL")).isEqualTo(3);
        assertThat(facetCount(byPreceptor, "type", "value", "VISIT")).isZero();
        assertThat(typeAndAuthor.get("total").asLong()).isZero();
        assertThat(facetCount(typeAndAuthor, "type", "value", "CALL")).isEqualTo(3);
    }

    @Test
    void authorFacetListsAuthorsAndTheSystemEntryAndIgnoresItsOwnFilter() throws Exception {
        seedContacts();

        JsonNode facets = json(facetsOf("search", tag, "types", "CALL", "authorPersonIds",
                String.valueOf(administrative.getId())));

        assertThat(facets.get("total").asLong()).isZero();
        assertThat(facetCount(facets, "author", "personId", String.valueOf(preceptor.getId()))).isEqualTo(3);
        assertThat(facetCount(facets, "author", "personId", String.valueOf(administrative.getId()))).isZero();
        assertThat(facetCount(facets, "author", "personId", null)).isZero();
        assertThat(facets.get("author").get(0).get("personId") == null
                || facets.get("author").get(0).get("personId").isNull()).isTrue();
        assertThat(facets.get("authorTruncated").asBoolean()).isFalse();
    }

    @Test
    void authorQueryNarrowsTheAuthorFacetAndLimitTruncatesIt() throws Exception {
        seedContacts();

        JsonNode narrowed = json(facetsOf("search", tag, "authorQuery", "benitez"));
        JsonNode limited = json(facetsOf("search", tag, "limit", "1"));

        assertThat(narrowed.get("author")).hasSize(1);
        assertThat(narrowed.get("author").get(0).get("label").asString()).contains("Carlos");
        assertThat(limited.get("authorTruncated").asBoolean()).isTrue();
        assertThat(limited.get("author")).hasSize(2);
    }

    @Test
    void everyFacetCountMatchesTheTotalOfTheListFilteredByThatValue() throws Exception {
        seedContacts();

        JsonNode facets = json(facetsOf("search", tag));

        for (String type : List.of("CALL", "MESSAGE", "VISIT", "NOTE")) {
            assertThat(facetCount(facets, "type", "value", type)).isEqualTo(
                    json(listOf("search", tag, "types", type)).get("totalElements").asLong());
        }
        assertThat(facetCount(facets, "author", "personId", String.valueOf(preceptor.getId()))).isEqualTo(
                json(listOf("search", tag, "authorPersonIds", String.valueOf(preceptor.getId()))).get("totalElements")
                        .asLong());
        assertThat(facetCount(facets, "author", "personId", null)).isEqualTo(
                json(listOf("search", tag, "systemAuthored", "true")).get("totalElements").asLong());
    }

    @Test
    void anEmptyResultIsAnEmptyPageAndNotAnError() throws Exception {
        seedContacts();

        JsonNode page = json(listOf("search", tag, "note", "inexistente"));

        assertThat(page.get("items")).isEmpty();
        assertThat(page.get("totalElements").asLong()).isZero();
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
