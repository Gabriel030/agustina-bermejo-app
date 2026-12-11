package com.red_escuela.backend.security;

import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.testsupport.SlowTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SlowTest(reason = "levanta el contexto completo para recorrer un endpoint por rol")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class GridGrantChangesOutcomeIT extends AuthorizationMatrixSupport {

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private PermissionSnapshotCache cache;

    @AfterEach
    void restoreSeed() {
        jdbcTemplate.update("delete from role_permission where role = 'PRECEPTOR' and permission_id in (select id from permission where code = 'platform.read_institute_settings')");
        cache.invalidate();
    }

    @Test
    void grantingAPermissionOfTheSeedOpensTheEndpointAndRevokingItClosesItAgain() throws Exception {
        MappedEndpoint endpoint = mappedEndpoints().stream()
                .filter(candidate -> candidate.key().equals("GET /institute-settings"))
                .findFirst().orElseThrow();

        int before = statusOf(endpoint, "", MatrixRole.PRECEPTOR);
        jdbcTemplate.update("insert into role_permission (role, permission_id) select 'PRECEPTOR', id from permission where code = 'platform.read_institute_settings'");
        cache.invalidate();
        int granted = statusOf(endpoint, "", MatrixRole.PRECEPTOR);
        jdbcTemplate.update("delete from role_permission where role = 'PRECEPTOR' and permission_id in (select id from permission where code = 'platform.read_institute_settings')");
        cache.invalidate();
        int revoked = statusOf(endpoint, "", MatrixRole.PRECEPTOR);

        assertThat(before).isEqualTo(403);
        assertThat(granted).isNotIn(401, 403);
        assertThat(revoked).isEqualTo(403);
    }
}
