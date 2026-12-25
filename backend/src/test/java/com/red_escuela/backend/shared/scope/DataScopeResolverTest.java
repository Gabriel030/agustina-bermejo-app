package com.red_escuela.backend.shared.scope;

import com.red_escuela.backend.shared.permission.PermissionGate;
import com.red_escuela.backend.testsupport.PermissionGates;
import com.red_escuela.backend.shared.permission.PermissionSnapshot;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DataScopeResolverTest {

    private static final String PERMISSION = "attendance.access_all_sections";
    private static final Long PERSON_ID = 7L;

    private final DataScopeLinkSource teachingSource = personId ->
            new DataScopeLinks(Set.of(1L), Set.of(10L), Set.of());
    private final DataScopeLinkSource preceptorSource = personId ->
            new DataScopeLinks(Set.of(2L), Set.of(20L), Set.of(300L));

    private DataScopeResolver resolverGranting(Map<String, Set<String>> permissionsByRole) {
        PermissionSnapshotCache cache = mock(PermissionSnapshotCache.class);
        when(cache.current()).thenReturn(new PermissionSnapshot(permissionsByRole));
        return new DataScopeResolver(PermissionGates.withoutPersonExtensions(cache), List.of(teachingSource, preceptorSource));
    }

    private static Authentication personWithRoles(String... roles) {
        return new TestingAuthenticationToken(String.valueOf(PERSON_ID), "n/a", roles);
    }

    @Test
    void givenRoleGrantingTheAccessAllPermission_whenResolving_thenScopeIsUnrestricted() {
        DataScopeResolver resolver = resolverGranting(Map.of("PRECEPTOR", Set.of(PERMISSION)));

        DataScope scope = resolver.resolve(personWithRoles("ROLE_PRECEPTOR"), PERMISSION);

        assertThat(scope.unrestricted()).isTrue();
        assertThat(scope.coversSubjectSection(99L)).isTrue();
        assertThat(scope.coversCourseSection(99L)).isTrue();
        assertThat(scope.coversProgramCohort(99L)).isTrue();
    }

    @Test
    void givenRoleWithoutTheAccessAllPermission_whenResolving_thenScopeIsTheUnionOfAllLinkSources() {
        DataScopeResolver resolver = resolverGranting(Map.of("DOCENTE", Set.of("attendance.read_section")));

        DataScope scope = resolver.resolve(personWithRoles("ROLE_DOCENTE"), PERMISSION);

        assertThat(scope.unrestricted()).isFalse();
        assertThat(scope.subjectSectionIds()).containsExactlyInAnyOrder(1L, 2L);
        assertThat(scope.courseSectionIds()).containsExactlyInAnyOrder(10L, 20L);
        assertThat(scope.programCohortIds()).containsExactly(300L);
    }

    @Test
    void givenRoleWithoutAnyPermissionAndNoLinks_whenResolving_thenNothingIsCovered() {
        PermissionSnapshotCache cache = mock(PermissionSnapshotCache.class);
        when(cache.current()).thenReturn(new PermissionSnapshot(Map.of()));
        DataScopeResolver resolver = new DataScopeResolver(PermissionGates.withoutPersonExtensions(cache), List.of(personId -> DataScopeLinks.none()));

        DataScope scope = resolver.resolve(personWithRoles("ROLE_PROBE"), PERMISSION);

        assertThat(scope.unrestricted()).isFalse();
        assertThat(scope.coversSubjectSection(1L)).isFalse();
        assertThat(scope.coversCourseSection(1L)).isFalse();
        assertThat(scope.coversProgramCohort(1L)).isFalse();
    }

    @Test
    void givenSectionIdsSharedByBothKinds_whenCovering_thenKindsAreNotMixed() {
        DataScopeResolver resolver = resolverGranting(Map.of());

        DataScope scope = resolver.resolve(personWithRoles("ROLE_DOCENTE"), PERMISSION);

        assertThat(scope.coversSubjectSection(10L)).isFalse();
        assertThat(scope.coversCourseSection(1L)).isFalse();
    }

    @Test
    void givenNoAuthentication_whenResolving_thenNothingIsCovered() {
        DataScopeResolver resolver = resolverGranting(Map.of("PRECEPTOR", Set.of(PERMISSION)));

        DataScope scope = resolver.resolve(null, PERMISSION);

        assertThat(scope.unrestricted()).isFalse();
        assertThat(scope.subjectSectionIds()).isEmpty();
    }
}
