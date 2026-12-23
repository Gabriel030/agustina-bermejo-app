package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.exception.InvalidBrandingImageException;
import com.red_escuela.backend.testsupport.SharedMockBeans;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@SharedMockBeans
class InstitutionBrandingApplierIT extends AbstractIntegrationTest {

    private static final byte[] SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"10\" height=\"10\"></svg>".getBytes(StandardCharsets.UTF_8);

    @Autowired
    private InstitutionBrandingApplier applier;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    @AfterEach
    void clean() {
        jdbc.update("delete from institution_branding");
    }

    @Test
    void applyingALogoWithoutAnAuthenticatedActorStoresItWithoutAuthor() {
        applier.apply("LIGHT", SVG);

        assertThat(jdbc.queryForObject("select content_type from institution_branding where kind = 'LIGHT'", String.class)).isEqualTo("image/svg+xml");
        assertThat(jdbc.queryForObject("select updated_by_id from institution_branding where kind = 'LIGHT'", Long.class)).isNull();
    }

    @Test
    void applyingAnotherLogoOfTheSameKindReplacesIt() {
        applier.apply("LIGHT", SVG);
        byte[] replacement = "<svg xmlns=\"http://www.w3.org/2000/svg\"><g/></svg>".getBytes(StandardCharsets.UTF_8);
        applier.apply("LIGHT", replacement);

        assertThat(jdbc.queryForObject("select count(*) from institution_branding", Long.class)).isEqualTo(1L);
        assertThat(jdbc.queryForObject("select octet_length(content) from institution_branding", Integer.class)).isEqualTo(replacement.length);
    }

    @Test
    void removingALogoThatDoesNotExistDoesNothing() {
        applier.remove("DARK");

        assertThat(jdbc.queryForObject("select count(*) from institution_branding", Long.class)).isZero();
    }

    @Test
    void removingAnExistingLogoDeletesIt() {
        applier.apply("DARK", SVG);

        applier.remove("DARK");

        assertThat(jdbc.queryForObject("select count(*) from institution_branding", Long.class)).isZero();
    }

    @Test
    void validatingAnInvalidImageFailsWithoutStoringAnything() {
        assertThatThrownBy(() -> applier.apply("ICON", SVG)).isInstanceOf(InvalidBrandingImageException.class);
        assertThatThrownBy(() -> applier.validate("LIGHT", new byte[0])).isInstanceOf(InvalidBrandingImageException.class);
        assertThat(applier.validate("LIGHT", SVG)).isEqualTo("image/svg+xml");
        assertThat(jdbc.queryForObject("select count(*) from institution_branding", Long.class)).isZero();
    }
}
