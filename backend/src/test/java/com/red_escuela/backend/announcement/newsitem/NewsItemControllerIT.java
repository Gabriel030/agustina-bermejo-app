package com.red_escuela.backend.announcement.newsitem;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class NewsItemControllerIT extends AbstractIntegrationTest {

    private static final AtomicLong SEQUENCE = new AtomicLong(72_000_000L);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void clearNewsItems() {
        jdbc.update("delete from news_item");
    }

    @Test
    void directorCreatesPublishesAndWithdrawsAndStudentSeesOnlyWhilePublished() throws Exception {
        String director = tokenWithRole("DIRECTOR");
        String student = tokenWithRole("ALUMNO");
        long id = create(director, "Muestra anual", "Viernes 18 a las 19:00.", "/calendario")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.publishedAt").doesNotExist())
                .andReturn().getResponse().getContentAsString().transform(NewsItemControllerIT::idOf);

        mockMvc.perform(get("/me/news-items").header("Authorization", bearer(student)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(post("/news-items/{id}/publish", id).header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.publishedAt").exists());
        mockMvc.perform(get("/me/news-items").header("Authorization", bearer(student)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("Muestra anual"))
                .andExpect(jsonPath("$[0].body").value("Viernes 18 a las 19:00."))
                .andExpect(jsonPath("$[0].linkUrl").value("/calendario"));
        assertThat(jdbc.queryForObject("select published_by_id is not null from news_item where id = ?", Boolean.class, id)).isTrue();

        mockMvc.perform(post("/news-items/{id}/withdraw", id).header("Authorization", bearer(director)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));
        mockMvc.perform(get("/me/news-items").header("Authorization", bearer(student)))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void administrativeCanManageNewsItems() throws Exception {
        String administrative = tokenWithRole("ADMINISTRATIVO");
        create(administrative, "Título", "Texto", null).andExpect(status().isCreated());
        mockMvc.perform(get("/news-items").header("Authorization", bearer(administrative)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void deputyDirectorCanManageNewsItems() throws Exception {
        String deputyDirector = tokenWithRole("SUBDIRECTOR");
        long id = create(deputyDirector, "Título", "Texto", null).andExpect(status().isCreated()).andReturn().getResponse()
                .getContentAsString().transform(NewsItemControllerIT::idOf);
        mockMvc.perform(post("/news-items/" + id + "/publish").header("Authorization", bearer(deputyDirector)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/news-items/" + id + "/withdraw").header("Authorization", bearer(deputyDirector)))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/news-items/" + id).header("Authorization", bearer(deputyDirector)))
                .andExpect(status().isNoContent());
    }

    @Test
    void studentTeacherAndPreceptorCannotManageNewsItems() throws Exception {
        long id = create(tokenWithRole("DIRECTOR"), "Título", "Texto", null).andReturn().getResponse().getContentAsString()
                .transform(NewsItemControllerIT::idOf);
        for (String role : new String[] {"ALUMNO", "DOCENTE", "PRECEPTOR"}) {
            String token = tokenWithRole(role);
            create(token, "Otro", "Texto", null).andExpect(status().isForbidden());
            mockMvc.perform(get("/news-items").header("Authorization", bearer(token))).andExpect(status().isForbidden());
            mockMvc.perform(put("/news-items/{id}", id).header("Authorization", bearer(token))
                    .contentType(MediaType.APPLICATION_JSON).content(body("Otro", "Texto", null))).andExpect(status().isForbidden());
            mockMvc.perform(post("/news-items/{id}/publish", id).header("Authorization", bearer(token))).andExpect(status().isForbidden());
            mockMvc.perform(post("/news-items/{id}/withdraw", id).header("Authorization", bearer(token))).andExpect(status().isForbidden());
            mockMvc.perform(delete("/news-items/{id}", id).header("Authorization", bearer(token))).andExpect(status().isForbidden());
        }
        assertThat(jdbc.queryForObject("select count(*) from news_item", Integer.class)).isEqualTo(1);
    }

    @Test
    void anonymousCannotReadNewsItems() throws Exception {
        mockMvc.perform(get("/me/news-items")).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidFieldsAreRejected() throws Exception {
        String director = tokenWithRole("DIRECTOR");
        create(director, "", "Texto", null).andExpect(status().isBadRequest());
        create(director, "   ", "Texto", null).andExpect(status().isBadRequest());
        create(director, "x".repeat(121), "Texto", null).andExpect(status().isBadRequest());
        create(director, "Título", "", null).andExpect(status().isBadRequest());
        create(director, "Título", "x".repeat(401), null).andExpect(status().isBadRequest());
        for (String link : new String[] {"http://sitio.com", "javascript:alert(1)", "//evil.com", "ftp://x.com/a", "https://con espacio.com", "calendario", "  ", ""}) {
            create(director, "Título", "Texto", link).andExpect(status().isBadRequest());
        }
        assertThat(jdbc.queryForObject("select count(*) from news_item", Integer.class)).isZero();
    }

    @Test
    void secureAndInternalLinksAreAccepted() throws Exception {
        String director = tokenWithRole("DIRECTOR");
        create(director, "Título", "Texto", "https://agustinabermejo.edu.ar/muestra").andExpect(status().isCreated());
        create(director, "Título", "Texto", "/alumno/mis-cursos").andExpect(status().isCreated());
        create(director, "Título", "Texto", null).andExpect(status().isCreated()).andExpect(jsonPath("$.linkUrl").doesNotExist());
    }

    @Test
    void updateRewritesTheItemAndKeepsItPublished() throws Exception {
        String director = tokenWithRole("DIRECTOR");
        long id = create(director, "Viejo", "Texto viejo", null).andReturn().getResponse().getContentAsString().transform(NewsItemControllerIT::idOf);
        mockMvc.perform(post("/news-items/{id}/publish", id).header("Authorization", bearer(director))).andExpect(status().isOk());
        mockMvc.perform(put("/news-items/{id}", id).header("Authorization", bearer(director))
                        .contentType(MediaType.APPLICATION_JSON).content(body("Nuevo", "Texto nuevo", "/calendario")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Nuevo"))
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
        mockMvc.perform(put("/news-items/{id}", 999_999_999L).header("Authorization", bearer(director))
                .contentType(MediaType.APPLICATION_JSON).content(body("Nuevo", "Texto", null))).andExpect(status().isNotFound());
    }

    @Test
    void sixthPublicationIsRejectedUntilOneIsWithdrawn() throws Exception {
        String director = tokenWithRole("DIRECTOR");
        long[] ids = new long[6];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = create(director, "Novedad " + i, "Texto", null).andReturn().getResponse().getContentAsString().transform(NewsItemControllerIT::idOf);
        }
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/news-items/{id}/publish", ids[i]).header("Authorization", bearer(director))).andExpect(status().isOk());
        }
        mockMvc.perform(post("/news-items/{id}/publish", ids[5]).header("Authorization", bearer(director)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PUBLISHED_NEWS_ITEM_LIMIT_REACHED"));
        mockMvc.perform(post("/news-items/{id}/publish", ids[0]).header("Authorization", bearer(director))).andExpect(status().isOk());
        mockMvc.perform(post("/news-items/{id}/withdraw", ids[0]).header("Authorization", bearer(director))).andExpect(status().isOk());
        mockMvc.perform(post("/news-items/{id}/publish", ids[5]).header("Authorization", bearer(director))).andExpect(status().isOk());
    }

    @Test
    void publishedItemsComeNewestFirstAndDeleteRemovesTheItem() throws Exception {
        String director = tokenWithRole("DIRECTOR");
        String student = tokenWithRole("ALUMNO");
        long first = create(director, "Primera", "Texto", null).andReturn().getResponse().getContentAsString().transform(NewsItemControllerIT::idOf);
        long second = create(director, "Segunda", "Texto", null).andReturn().getResponse().getContentAsString().transform(NewsItemControllerIT::idOf);
        mockMvc.perform(post("/news-items/{id}/publish", first).header("Authorization", bearer(director))).andExpect(status().isOk());
        mockMvc.perform(post("/news-items/{id}/publish", second).header("Authorization", bearer(director))).andExpect(status().isOk());
        mockMvc.perform(get("/me/news-items").header("Authorization", bearer(student)))
                .andExpect(jsonPath("$[0].title").value("Segunda"))
                .andExpect(jsonPath("$[1].title").value("Primera"));

        mockMvc.perform(delete("/news-items/{id}", second).header("Authorization", bearer(director))).andExpect(status().isNoContent());
        mockMvc.perform(delete("/news-items/{id}", second).header("Authorization", bearer(director))).andExpect(status().isNotFound());
        mockMvc.perform(get("/me/news-items").header("Authorization", bearer(student)))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].title").value("Primera"));
    }

    @Test
    void databaseRejectsAPublishedItemWithoutPublicationData() {
        Long personId = jdbc.queryForObject("select id from person limit 1", Long.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
                "insert into news_item (title, body, status, created_by_id, created_at, updated_at) values ('t', 'b', 'PUBLISHED', ?, now(), now())", personId))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> jdbc.update(
                "insert into news_item (title, body, link_url, status, created_by_id, created_at, updated_at) values ('t', 'b', 'http://x.com', 'DRAFT', ?, now(), now())", personId))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void audienceDecidesWhichRolesSeeThePublishedItem() throws Exception {
        String director = tokenWithRole("DIRECTOR");
        long id = createRaw(director, "{\"title\":\"x\",\"body\":\"x\",\"audience\":[\"DOCENTE\"]}");
        publish(director, id);
        assertThat(visibleCount(tokenWithRole("DOCENTE"))).isEqualTo(1);
        assertThat(visibleCount(tokenWithRole("ALUMNO"))).isZero();
        assertThat(visibleCount(tokenWithRole("PRECEPTOR"))).isZero();
    }

    @Test
    void anyExistingRoleCanBeTargetedAndSeesTheItem() throws Exception {
        String director = tokenWithRole("DIRECTOR");
        jdbc.update("insert into role (name, label, staff) values ('NEWS_READER', 'Lector', true)");
        try {
            long id = createRaw(director, "{\"title\":\"x\",\"body\":\"x\",\"audience\":[\"NEWS_READER\"]}");
            publish(director, id);
            assertThat(visibleCount(tokenWithRole("NEWS_READER"))).isEqualTo(1);
            assertThat(visibleCount(tokenWithRole("ALUMNO"))).isZero();
        } finally {
            jdbc.update("delete from news_item");
            jdbc.update("delete from person_role where role_id in (select id from role where name = 'NEWS_READER')");
            jdbc.update("delete from role where name = 'NEWS_READER'");
        }
    }

    @Test
    void unknownOrPlatformAudienceRoleIsRejected() throws Exception {
        String director = tokenWithRole("DIRECTOR");
        for (String role : new String[] {"NOBODY", "PLATFORM_ADMIN"}) {
            mockMvc.perform(post("/news-items").header("Authorization", bearer(director))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"x\",\"body\":\"x\",\"audience\":[\"" + role + "\"]}"))
                    .andExpect(status().isBadRequest());
        }
        assertThat(jdbc.queryForObject("select count(*) from news_item", Integer.class)).isZero();
    }

    @Test
    void teachingSelfServiceFollowsTheRoleTraitAndNotTheRoleName() throws Exception {
        jdbc.update("insert into role (name, label, staff) values ('WORKSHOP_GUIDE', 'Guía', true)");
        try {
            String guide = tokenWithRole("WORKSHOP_GUIDE");
            mockMvc.perform(get("/me/teaching-sections").header("Authorization", bearer(guide)))
                    .andExpect(status().isForbidden());
            jdbc.update("update role set teaches = true where name = 'WORKSHOP_GUIDE'");
            mockMvc.perform(get("/me/teaching-sections").header("Authorization", bearer(guide)))
                    .andExpect(status().isNotFound());
        } finally {
            jdbc.update("delete from person_role where role_id in (select id from role where name = 'WORKSHOP_GUIDE')");
            jdbc.update("delete from role where name = 'WORKSHOP_GUIDE'");
        }
    }

    @Test
    void publishingWithoutAudienceIsRejected() throws Exception {
        String director = tokenWithRole("DIRECTOR");
        long id = createRaw(director, "{\"title\":\"x\",\"body\":\"x\",\"audience\":[]}");
        mockMvc.perform(post("/news-items/{id}/publish", id).header("Authorization", bearer(director)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("NEWS_ITEM_AUDIENCE_REQUIRED"));
    }

    @Test
    void scheduledAndExpiredItemsAreHiddenFromStudents() throws Exception {
        String director = tokenWithRole("DIRECTOR");
        String student = tokenWithRole("ALUMNO");
        publish(director, createRaw(director, "{\"title\":\"future\",\"body\":\"x\",\"visibleFrom\":\"2099-01-01\"}"));
        publish(director, createRaw(director, "{\"title\":\"past\",\"body\":\"x\",\"visibleUntil\":\"2000-01-01\"}"));
        publish(director, createRaw(director, "{\"title\":\"open\",\"body\":\"x\",\"visibleFrom\":\"2000-01-01\",\"visibleUntil\":\"2099-01-01\"}"));
        mockMvc.perform(get("/me/news-items").header("Authorization", bearer(student)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].title").value("open"));
    }

    @Test
    void rangeEndingBeforeItStartsIsRejected() throws Exception {
        mockMvc.perform(post("/news-items").header("Authorization", bearer(tokenWithRole("DIRECTOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\",\"body\":\"x\",\"visibleFrom\":\"2030-02-01\",\"visibleUntil\":\"2030-01-01\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("NEWS_ITEM_VISIBILITY_RANGE_INVALID"));
    }

    @Test
    void manualOrderIsPersistedAndShownToStudents() throws Exception {
        String director = tokenWithRole("DIRECTOR");
        long first = createRaw(director, "{\"title\":\"first\",\"body\":\"x\"}");
        long second = createRaw(director, "{\"title\":\"second\",\"body\":\"x\"}");
        publish(director, first);
        publish(director, second);
        mockMvc.perform(put("/news-items/order").header("Authorization", bearer(director))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[" + second + "," + first + "]}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(second)).andExpect(jsonPath("$[0].displayOrder").value(1));
        mockMvc.perform(get("/me/news-items").header("Authorization", bearer(tokenWithRole("ALUMNO"))))
                .andExpect(jsonPath("$[0].title").value("second")).andExpect(jsonPath("$[1].title").value("first"));
    }

    @Test
    void reorderingIgnoresUnknownItems() throws Exception {
        mockMvc.perform(put("/news-items/order").header("Authorization", bearer(tokenWithRole("DIRECTOR")))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[999999999]}"))
                .andExpect(status().isOk());
    }

    private long createRaw(String token, String json) throws Exception {
        return idOf(mockMvc.perform(post("/news-items").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }

    private void publish(String token, long id) throws Exception {
        mockMvc.perform(post("/news-items/{id}/publish", id).header("Authorization", bearer(token))).andExpect(status().isOk());
    }

    private int visibleCount(String token) throws Exception {
        return Integer.parseInt(String.valueOf(com.jayway.jsonpath.JsonPath.<java.util.List<Object>>read(
                mockMvc.perform(get("/me/news-items").header("Authorization", bearer(token))).andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString(), "$").size()));
    }

    private ResultActions create(String token, String title, String text, String link) throws Exception {
        return mockMvc.perform(post("/news-items").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(body(title, text, link)));
    }

    private static String body(String title, String text, String link) {
        String linkJson = link == null ? "null" : "\"" + link + "\"";
        return "{\"title\":\"" + title + "\",\"body\":\"" + text + "\",\"linkUrl\":" + linkJson + "}";
    }

    private static long idOf(String json) {
        return Long.parseLong(json.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    private static String bearer(String token) {
        return "Bearer " + token;
    }

    private String tokenWithRole(String roleName) {
        Person person = transactionTemplate.execute(status -> {
            long sequence = SEQUENCE.incrementAndGet();
            Address address = new Address();
            entityManager.persist(address);
            Person created = new Person();
            created.setName("Persona");
            created.setLastname("Novedades");
            created.setDni(Long.toString(sequence));
            created.setUsername("novedades" + sequence);
            created.setEmail("novedades" + sequence + "@example.com");
            created.setAddress(address);
            created.setStatus(StatusType.ACTIVE);
            created.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
            entityManager.persist(created);
            entityManager.flush();
            created.getRoles().size();
            return created;
        });
        return jwtService.generateAccessToken(person);
    }
}
