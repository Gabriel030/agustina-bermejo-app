package com.red_escuela.backend.shared.permission;

import com.red_escuela.backend.config.RoleAuthorityExpander;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.annotation.AnnotationTemplateExpressionDefaults;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("gate-probe")
@WebMvcTest(GateProbeController.class)
@Import({PermissionGate.class, PermissionSnapshotCache.class, InMemoryPermissionPolicyStore.class,
        GateProbeService.class, GateProbeController.class, PermissionGateWebTest.ProbeConfig.class})
class PermissionGateWebTest {


    static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    static class ProbeApplication {
    }

    @TestConfiguration
    @EnableMethodSecurity
    static class ProbeConfig {

        @Bean
        static AnnotationTemplateExpressionDefaults templateDefaults() {
            return new AnnotationTemplateExpressionDefaults();
        }

        @Bean
        MutableClock mutableClock() {
            return new MutableClock();
        }

        @Bean
        SecurityFilterChain probeChain(HttpSecurity http) throws Exception {
            http.csrf(csrf -> csrf.disable())
                    .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                    .exceptionHandling(handling -> handling.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)));
            return http.build();
        }
    }

    @Autowired
    MockMvc mockMvc;
    @Autowired
    InMemoryPermissionPolicyStore store;
    @Autowired
    PermissionSnapshotCache cache;
    @Autowired
    MutableClock clock;

    @BeforeEach
    void reset() {
        store.replace(PermissionSnapshot.EMPTY);
        cache.invalidate();
        clock.now = Instant.parse("2026-01-01T00:00:00Z");
    }

    private void configure(String role, String... permissions) {
        store.replace(new PermissionSnapshot(Map.of(role, Set.of(permissions))));
        cache.invalidate();
    }

    @Test
    @WithMockUser(roles = "DOCENTE")
    void gridGrantOpensTheEndpointOnEveryLayer() throws Exception {
        configure("DOCENTE", "probe.read", "probe.meta", "probe.usecase");
        for (String path : List.of("/probe/controller", "/probe/meta", "/probe/usecase")) {
            mockMvc.perform(get(path)).andExpect(status().isOk());
        }
    }

    @Test
    @WithMockUser(roles = "DOCENTE")
    void missingGridGrantDeniesOnEveryLayer() throws Exception {
        configure("DOCENTE", "probe.other");
        for (String path : List.of("/probe/controller", "/probe/meta", "/probe/usecase", "/probe/single")) {
            mockMvc.perform(get(path)).andExpect(status().isForbidden());
        }
    }

    @Test
    @WithMockUser(roles = "DOCENTE")
    void emptyGridDeniesEveryone() throws Exception {
        mockMvc.perform(get("/probe/controller")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ALUMNO")
    void roleWithoutGrantGets403() throws Exception {
        configure("DOCENTE", "probe.read");
        mockMvc.perform(get("/probe/controller")).andExpect(status().isForbidden());
    }

    @Test
    void anonymousGets401() throws Exception {
        mockMvc.perform(get("/probe/controller")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/probe/usecase")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "DOCENTE")
    void snapshotIsCachedUntilTtlExpires() throws Exception {
        configure("DOCENTE", "probe.read");
        int base = store.loadCount();
        mockMvc.perform(get("/probe/controller")).andExpect(status().isOk());
        mockMvc.perform(get("/probe/controller")).andExpect(status().isOk());
        assertThat(store.loadCount()).isEqualTo(base + 1);
        clock.now = clock.now.plus(Duration.ofSeconds(29));
        mockMvc.perform(get("/probe/controller")).andExpect(status().isOk());
        assertThat(store.loadCount()).isEqualTo(base + 1);
        clock.now = clock.now.plus(Duration.ofSeconds(2));
        mockMvc.perform(get("/probe/controller")).andExpect(status().isOk());
        assertThat(store.loadCount()).isEqualTo(base + 2);
    }

    @Test
    @WithMockUser(roles = "DOCENTE")
    void staleSnapshotServedWithinTtlUntilInvalidated() throws Exception {
        configure("DOCENTE", "probe.read");
        mockMvc.perform(get("/probe/controller")).andExpect(status().isOk());
        store.replace(new PermissionSnapshot(Map.of("DOCENTE", Set.of())));
        mockMvc.perform(get("/probe/controller")).andExpect(status().isOk());
        cache.invalidate();
        mockMvc.perform(get("/probe/controller")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {"SUBDIRECTOR", "ADMINISTRATIVO"})
    void subdirectorWithOwnGrantIsAllowedWithoutInheritance() throws Exception {
        configure("SUBDIRECTOR", "probe.noinherit");
        mockMvc.perform(get("/probe/no-inheritance")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = {"SUBDIRECTOR", "ADMINISTRATIVO"})
    void subdirectorWithoutOwnGrantIsDeniedEvenIfAdministrativeHasIt() throws Exception {
        store.replace(new PermissionSnapshot(Map.of("ADMINISTRATIVO", Set.of("probe.noinherit"), "SUBDIRECTOR", Set.of())));
        cache.invalidate();
        mockMvc.perform(get("/probe/no-inheritance")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {"SUBDIRECTOR", "ADMINISTRATIVO", "DOCENTE"})
    void subdirectorStillPassesPlainAllowsThroughInheritedRole() throws Exception {
        configure("ADMINISTRATIVO", "probe.usecase");
        mockMvc.perform(get("/probe/usecase")).andExpect(status().isOk());
    }

    @Test
    void anonymousIsUnauthorizedWithoutInheritance() throws Exception {
        mockMvc.perform(get("/probe/no-inheritance")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = {"SUBDIRECTOR", "ADMINISTRATIVO", "DOCENTE"})
    void subdirectorKeepsNonInheritedRolesWhenTheyHoldTheGrant() throws Exception {
        configure("DOCENTE", "probe.noinherit");
        mockMvc.perform(get("/probe/no-inheritance")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = {"SUBDIRECTOR", "ADMINISTRATIVO", "DOCENTE"})
    void subdirectorWithNonInheritedRoleWithoutGrantIsDenied() throws Exception {
        mockMvc.perform(get("/probe/no-inheritance")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PRECEPTOR")
    void roleWithoutInheritanceIsEvaluatedNormally() throws Exception {
        mockMvc.perform(get("/probe/no-inheritance")).andExpect(status().isForbidden());
        configure("PRECEPTOR", "probe.noinherit");
        mockMvc.perform(get("/probe/no-inheritance")).andExpect(status().isOk());
    }

    @Test
    void authoritiesBuiltByRoleAuthorityExpanderAreAllowedForSubdirectorWithOwnGrant() throws Exception {
        configure("SUBDIRECTOR", "probe.noinherit");
        mockMvc.perform(get("/probe/no-inheritance")
                .with(user("sub").roles(RoleAuthorityExpander.expand(List.of("SUBDIRECTOR")).toArray(String[]::new))))
                .andExpect(status().isOk());
    }

    @Test
    void authoritiesBuiltByRoleAuthorityExpanderAreDeniedForSubdirectorWithoutOwnGrant() throws Exception {
        configure("ADMINISTRATIVO", "probe.noinherit");
        mockMvc.perform(get("/probe/no-inheritance")
                .with(user("sub").roles(RoleAuthorityExpander.expand(List.of("SUBDIRECTOR")).toArray(String[]::new))))
                .andExpect(status().isForbidden());
    }
}
