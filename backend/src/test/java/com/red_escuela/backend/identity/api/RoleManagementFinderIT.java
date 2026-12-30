package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RoleManagementFinderIT extends AbstractIntegrationTest {

    @Autowired private RoleManagementFinder finder;
    @Autowired private JdbcTemplate jdbc;

    @ParameterizedTest
    @CsvSource({
            "DIRECTOR,DOCENTE;PRECEPTOR;ADMINISTRATIVO;SUBDIRECTOR,DOCENTE;PRECEPTOR;ADMINISTRATIVO;SUBDIRECTOR",
            "ADMINISTRATIVO,DOCENTE;PRECEPTOR,DOCENTE;PRECEPTOR",
            "SUBDIRECTOR,DOCENTE;PRECEPTOR,DOCENTE;PRECEPTOR",
            "DOCENTE,,",
            "PRECEPTOR,,",
            "ALUMNO,,",
            "PLATFORM_ADMIN,,"
    })
    void givenSeededRole_whenAskingWhatItManages_thenVisibleAndAssignableMatchTheFormerFixedRules(
            String actor, String visible, String assignable) {
        assertThat(finder.visibleRoleNames(List.of(actor))).containsExactlyInAnyOrderElementsOf(split(visible));
        assertThat(finder.assignableRoleNames(List.of(actor))).containsExactlyInAnyOrderElementsOf(split(assignable));
    }

    @Test
    void givenNewRoleManagingAnother_whenAskingVisibleAndAssignable_thenTheNewRowDecides() {
        jdbc.update("insert into role (name, label, staff) values ('COORDINADOR', 'Coordinador', true)");
        jdbc.update("""
                insert into role_manages (actor_role_id, target_role_id, can_assign)
                select actor.id, target.id, true
                from role actor, role target
                where actor.name = 'COORDINADOR' and target.name = 'DOCENTE'""");

        assertThat(finder.visibleRoleNames(List.of("COORDINADOR"))).containsExactly("DOCENTE");
        assertThat(finder.assignableRoleNames(List.of("COORDINADOR"))).containsExactly("DOCENTE");
        assertThat(finder.canView(List.of("COORDINADOR"), List.of("DOCENTE"))).isTrue();
        assertThat(finder.canView(List.of("COORDINADOR"), List.of("PRECEPTOR"))).isFalse();
    }

    @Test
    void givenNoActorRoles_whenAskingWhatItManages_thenNothing() {
        assertThat(finder.visibleRoleNames(List.of())).isEmpty();
        assertThat(finder.assignableRoleNames(List.of())).isEmpty();
        assertThat(finder.canView(List.of(), List.of("DOCENTE"))).isFalse();
    }

    private List<String> split(String semicolonSeparated) {
        return semicolonSeparated == null ? List.of() : List.of(semicolonSeparated.split(";"));
    }
}
