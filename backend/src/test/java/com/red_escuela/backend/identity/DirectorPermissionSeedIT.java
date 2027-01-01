package com.red_escuela.backend.identity;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.shared.permission.RequiresPermissionWithoutInheritance;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DirectorPermissionSeedIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @Test
    void directorHoldsEveryAccessPermissionOfTheCatalogInTheGrid() {
        Integer catalogSize = jdbcTemplate.queryForObject("select count(*) from permission where module not in ('menu', 'notice')", Integer.class);
        Integer directorGrants = jdbcTemplate.queryForObject("select count(*) from role_permission rp join permission p on p.id = rp.permission_id where rp.role = 'DIRECTOR' and p.module not in ('menu', 'notice')", Integer.class);

        assertThat(directorGrants).isEqualTo(catalogSize);
    }

    @Test
    void everyPermissionCodeUsedByAnEndpointExistsInTheCatalog() {
        Set<String> catalog = new HashSet<>(jdbcTemplate.queryForList("select code from permission", String.class));
        Set<String> used = new HashSet<>();
        for (HandlerMethod handler : handlerMapping.getHandlerMethods().values()) {
            RequiresPermission standard = handler.getMethodAnnotation(RequiresPermission.class);
            RequiresPermissionWithoutInheritance withoutInheritance = handler.getMethodAnnotation(RequiresPermissionWithoutInheritance.class);
            if (standard != null) {
                used.add(standard.code());
            }
            if (withoutInheritance != null) {
                used.add(withoutInheritance.code());
            }
        }

        assertThat(used).isNotEmpty();
        assertThat(used).isSubsetOf(catalog);
    }
}
