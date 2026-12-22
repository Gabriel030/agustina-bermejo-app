package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.exception.DirectorNotFoundException;
import com.red_escuela.backend.identity.exception.EmailAlreadyExistsException;
import com.red_escuela.backend.shared.domain.DocumentType;
import com.red_escuela.backend.testsupport.SharedMockBeans;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@SharedMockBeans
class DirectorAdministratorIT extends AbstractIntegrationTest {

    private static final String FIRST = "ana.dir-it@example.org";
    private static final String SECOND = "leo.dir-it@example.org";

    @Autowired
    private DirectorAdministrator administrator;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    @AfterEach
    void cleanUp() {
        jdbc.update("delete from person where email like '%.dir-it@example.org'");
    }

    @Test
    void createdDirectorIsListedAsActiveWithTemporaryPassword() {
        administrator.create("Ana", "Paz", FIRST, DocumentType.DNI, "30555111");

        assertThat(administrator.list()).contains(new DirectorSummary(FIRST, "Ana Paz", true));
        assertThat(jdbc.queryForObject("select must_change_password from person where email = ?", Boolean.class, FIRST)).isTrue();
    }

    @Test
    void creatingTheSameDirectorTwiceIsIdempotent() {
        administrator.create("Ana", "Paz", FIRST, DocumentType.DNI, "30555111");
        administrator.create("Ana", "Paz", FIRST, DocumentType.DNI, "30555111");

        assertThat(administrator.list().stream().filter(director -> director.email().equals(FIRST))).hasSize(1);
    }

    @Test
    void creatingADirectorWithTheEmailOfSomeoneWhoIsNotOneIsRefused() {
        jdbc.update("insert into address default values");
        jdbc.update("insert into person (username, email, status, address_id) select 'x.dir-it', 'x.dir-it@example.org', 'ACTIVE', max(id) from address");

        assertThatThrownBy(() -> administrator.create("Xi", "Zu", "x.dir-it@example.org", DocumentType.DNI, "30555333"))
                .isInstanceOf(EmailAlreadyExistsException.class);
    }

    @Test
    void deactivatedDirectorStaysListedAsInactiveWhenAnotherDirectorRemains() {
        administrator.create("Ana", "Paz", FIRST, DocumentType.DNI, "30555111");
        administrator.create("Leo", "Gil", SECOND, DocumentType.DNI, "30555222");

        administrator.deactivate(FIRST);
        administrator.deactivate(FIRST);

        assertThat(administrator.list()).contains(new DirectorSummary(FIRST, "Ana Paz", false), new DirectorSummary(SECOND, "Leo Gil", true));
    }

    @Test
    void resendingAccessToAnUnknownDirectorIsNotFound() {
        assertThatThrownBy(() -> administrator.resendAccess("nadie.dir-it@example.org")).isInstanceOf(DirectorNotFoundException.class);
    }
}
