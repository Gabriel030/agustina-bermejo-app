package com.red_escuela.backend.releasenotes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.testsupport.PreceptorTestFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@ActiveProfiles("test")
class ReleaseNotesSeenIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PreceptorTestFactory people;

    private Long directorId;

    @BeforeEach
    void createDirector() {
        directorId = people.createPersonWithRole("DIRECTOR");
    }

    @AfterEach
    void clearSeenRows() {
        SecurityContextHolder.clearContext();
        jdbc.update("delete from staff_release_note_seen");
    }

    @Test
    void personWithoutRowGetsNullLastSeenRelease() throws Exception {
        readSeen(directorId, "DIRECTOR", "DIRECTOR")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastSeenRelease").value((Object) null));
    }

    @Test
    void markingSeenIsReadBackByTheSameRole() throws Exception {
        markSeen(directorId, "DIRECTOR", "DIRECTOR", 56).andExpect(status().isNoContent());

        readSeen(directorId, "DIRECTOR", "DIRECTOR").andExpect(jsonPath("$.lastSeenRelease").value(56));
    }

    @Test
    void markingALowerReleaseAfterAHigherOneKeepsTheHigher() throws Exception {
        markSeen(directorId, "DIRECTOR", "DIRECTOR", 56).andExpect(status().isNoContent());
        markSeen(directorId, "DIRECTOR", "DIRECTOR", 54).andExpect(status().isNoContent());

        readSeen(directorId, "DIRECTOR", "DIRECTOR").andExpect(jsonPath("$.lastSeenRelease").value(56));
    }

    @Test
    void markingAsOneRoleDoesNotMarkTheOtherRole() throws Exception {
        Long personId = people.createPersonWithRole("DIRECTOR");
        jdbc.update("insert into person_role (person_id, role_id) select ?, id from role where name = 'DOCENTE'", personId);

        markSeen(personId, "DIRECTOR", "DIRECTOR", 56).andExpect(status().isNoContent());

        readSeen(personId, "DOCENTE", "DOCENTE").andExpect(jsonPath("$.lastSeenRelease").value((Object) null));
        readSeen(personId, "DIRECTOR", "DIRECTOR").andExpect(jsonPath("$.lastSeenRelease").value(56));
    }

    @Test
    void markingAsARoleThePersonDoesNotHoldIsBadRequest() throws Exception {
        markSeen(directorId, "DIRECTOR", "DOCENTE", 56).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("RELEASE_NOTE_ROLE_NOT_HELD"));

        assertThat(jdbc.queryForObject("select count(*) from staff_release_note_seen", Integer.class)).isZero();
    }

    @Test
    void readingAsARoleThePersonDoesNotHoldIsBadRequest() throws Exception {
        readSeen(directorId, "DIRECTOR", "DOCENTE").andExpect(status().isBadRequest());
    }

    @Test
    void releaseZeroNegativeOrMissingIsBadRequest() throws Exception {
        markSeen(directorId, "DIRECTOR", "DIRECTOR", 0).andExpect(status().isBadRequest());
        markSeen(directorId, "DIRECTOR", "DIRECTOR", -3).andExpect(status().isBadRequest());
        mockMvc.perform(put("/me/release-notes/seen").with(user(directorId.toString()).roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"DIRECTOR\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sameMarkTwiceIsNoContentBothTimesAndKeepsOneRow() throws Exception {
        markSeen(directorId, "DIRECTOR", "DIRECTOR", 56).andExpect(status().isNoContent());
        markSeen(directorId, "DIRECTOR", "DIRECTOR", 56).andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select count(*) from staff_release_note_seen where person_id = ?", Integer.class, directorId)).isEqualTo(1);
    }

    @Test
    void personIdInTheBodyIsIgnoredAndTheAuthenticatedPersonIsUsed() throws Exception {
        Long otherId = people.createPersonWithRole("DIRECTOR");

        mockMvc.perform(put("/me/release-notes/seen").with(user(directorId.toString()).roles("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"DIRECTOR\",\"release\":56,\"personId\":" + otherId + "}"))
                .andExpect(status().isNoContent());

        readSeen(otherId, "DIRECTOR", "DIRECTOR").andExpect(jsonPath("$.lastSeenRelease").value((Object) null));
        readSeen(directorId, "DIRECTOR", "DIRECTOR").andExpect(jsonPath("$.lastSeenRelease").value(56));
    }

    private ResultActions readSeen(Long personId, String authority, String role) throws Exception {
        return mockMvc.perform(get("/me/release-notes/seen").param("role", role).with(user(personId.toString()).roles(authority)));
    }

    private ResultActions markSeen(Long personId, String authority, String role, int release) throws Exception {
        String body = "{\"role\":\"%s\",\"release\":%d}".formatted(role, release);
        return mockMvc.perform(put("/me/release-notes/seen").with(user(personId.toString()).roles(authority))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
