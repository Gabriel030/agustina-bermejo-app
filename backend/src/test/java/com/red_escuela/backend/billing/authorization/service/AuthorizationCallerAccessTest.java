package com.red_escuela.backend.billing.authorization.service;

import com.red_escuela.backend.billing.authorization.domain.AuthorizationInboxAccessDeniedException;
import com.red_escuela.backend.billing.authorization.domain.AuthorizationRequest;
import com.red_escuela.backend.billing.authorization.domain.AuthorizationRequestAccessDeniedException;
import com.red_escuela.backend.billing.authorization.domain.OwnAuthorizationRequestDecisionException;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.permission.InMemoryPermissionPolicyStore;
import com.red_escuela.backend.shared.permission.PermissionGate;
import com.red_escuela.backend.shared.permission.PermissionMode;
import com.red_escuela.backend.shared.permission.PermissionSnapshot;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Clock;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthorizationCallerAccessTest {
    private static final String READ = "billing.read_authorization_requests";
    private static final String DECIDE = "billing.decide_authorization_request";
    private static final long REQUESTER_ID = 7L;
    private static final long DECIDER_ID = 9L;
    private static final PermissionMode[] GATE_MODES = {PermissionMode.ENFORCE};
    private static final PermissionMode[] MODES_WITHOUT_LEGACY_ROLES = {PermissionMode.LEGACY, PermissionMode.SHADOW};

    private final InMemoryPermissionPolicyStore store = new InMemoryPermissionPolicyStore();
    private final AuthorizationCallerAccess access = new AuthorizationCallerAccess(
            new PermissionGate(new PermissionSnapshotCache(store, Clock.systemUTC()), (role, permission, legacyDecision, permissionDecision) -> {
            }));

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void useGrid(PermissionMode mode, Map<String, Set<String>> grantsByRole) {
        Map<String, PermissionMode> modes = Map.of(
                PermissionSnapshot.modeKey("DIRECTOR", "billing"), mode,
                PermissionSnapshot.modeKey("ADMINISTRATIVO", "billing"), mode,
                PermissionSnapshot.modeKey("PRECEPTOR", "billing"), mode);
        Map<String, Set<String>> grants = new HashMap<>(grantsByRole);
        grants.putIfAbsent("DIRECTOR", Set.of(READ, DECIDE));
        store.replace(new PermissionSnapshot(grants, modes));
    }

    private void callerWithRoles(String... roles) {
        String[] authorities = Arrays.stream(roles).map(role -> "ROLE_" + role).toArray(String[]::new);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(Long.toString(DECIDER_ID), "n/a", AuthorityUtils.createAuthorityList(authorities)));
    }

    private static AuthorizationRequest requestedBy(long personId) {
        Person requester = new Person();
        requester.setId(personId);
        AuthorizationRequest request = mock(AuthorizationRequest.class);
        when(request.getRequestedBy()).thenReturn(requester);
        return request;
    }

    private static Person decider() {
        Person person = new Person();
        person.setId(DECIDER_ID);
        return person;
    }

    private static Map<String, Set<String>> administrativeReads() {
        return Map.of("ADMINISTRATIVO", Set.of(READ));
    }

    private static Map<String, Set<String>> preceptorDelegatedReadAndDecide() {
        return Map.of("ADMINISTRATIVO", Set.of(READ), "PRECEPTOR", Set.of(READ, DECIDE));
    }

    private void assertSeesOnlyOwnRequests() {
        AuthorizationCallerAccess.InboxScope scope = access.scopeOfCurrentCaller();

        assertThat(scope.includes(requestedBy(DECIDER_ID))).isTrue();
        assertThat(scope.includes(requestedBy(REQUESTER_ID))).isFalse();
    }

    @Test
    void givenLegacyOrShadowMode_whenAnAdministrativeScopesTheInbox_thenTheMigratedReadIsDenied() {
        for (PermissionMode mode : MODES_WITHOUT_LEGACY_ROLES) {
            useGrid(mode, administrativeReads());
            callerWithRoles("ADMINISTRATIVO");

            assertThatThrownBy(access::scopeOfCurrentCaller).isInstanceOf(AuthorizationInboxAccessDeniedException.class);
        }
    }

    @Test
    void givenDirectorInEitherMode_whenScopingTheInbox_thenSeesEveryRequest() {
        for (PermissionMode mode : GATE_MODES) {
            useGrid(mode, administrativeReads());
            callerWithRoles("DIRECTOR");

            assertThat(access.scopeOfCurrentCaller().includes(requestedBy(REQUESTER_ID))).isTrue();
        }
    }

    @Test
    void givenAdministrativeInEitherMode_whenScopingTheInbox_thenSeesOnlyOwnRequests() {
        for (PermissionMode mode : GATE_MODES) {
            useGrid(mode, administrativeReads());
            callerWithRoles("ADMINISTRATIVO");

            assertSeesOnlyOwnRequests();
        }
    }

    @Test
    void givenSubdirectorInEitherMode_whenScopingTheInbox_thenSeesOnlyOwnRequestsLikeAnAdministrative() {
        for (PermissionMode mode : GATE_MODES) {
            useGrid(mode, administrativeReads());
            callerWithRoles("SUBDIRECTOR", "ADMINISTRATIVO");

            assertSeesOnlyOwnRequests();
        }
    }

    @Test
    void givenDelegatedReaderInEnforce_whenScopingTheInbox_thenSeesOnlyOwnRequests() {
        useGrid(PermissionMode.ENFORCE, preceptorDelegatedReadAndDecide());
        callerWithRoles("PRECEPTOR");

        assertSeesOnlyOwnRequests();
    }

    @Test
    void givenDelegatedReaderInLegacy_whenScopingTheInbox_thenIsDenied() {
        useGrid(PermissionMode.LEGACY, preceptorDelegatedReadAndDecide());
        callerWithRoles("PRECEPTOR");

        assertThatThrownBy(access::scopeOfCurrentCaller).isInstanceOf(AuthorizationInboxAccessDeniedException.class);
    }

    @Test
    void givenRoleWithoutTheReadGrantInEnforce_whenScopingTheInbox_thenIsDenied() {
        useGrid(PermissionMode.ENFORCE, administrativeReads());
        callerWithRoles("PRECEPTOR");

        assertThatThrownBy(access::scopeOfCurrentCaller).isInstanceOf(AuthorizationInboxAccessDeniedException.class);
    }

    @Test
    void givenDirectorInEitherMode_whenDecidingARequestOfSomeoneElse_thenIsAllowed() {
        for (PermissionMode mode : GATE_MODES) {
            useGrid(mode, administrativeReads());
            callerWithRoles("DIRECTOR");

            access.requireMayDecide(requestedBy(REQUESTER_ID), decider());
        }
    }

    @Test
    void givenDirectorInEitherMode_whenDecidingOwnRequest_thenIsRefused() {
        for (PermissionMode mode : GATE_MODES) {
            useGrid(mode, administrativeReads());
            callerWithRoles("DIRECTOR");

            assertThatThrownBy(() -> access.requireMayDecide(requestedBy(DECIDER_ID), decider())).isInstanceOf(OwnAuthorizationRequestDecisionException.class);
        }
    }

    @Test
    void givenAdministrativeSubdirectorOrDelegateInEitherMode_whenDecidingARequest_thenIsRefusedEvenWithTheGridGrant() {
        for (PermissionMode mode : GATE_MODES) {
            useGrid(mode, preceptorDelegatedReadAndDecide());
            for (String[] roles : new String[][]{{"ADMINISTRATIVO"}, {"SUBDIRECTOR", "ADMINISTRATIVO"}, {"PRECEPTOR"}}) {
                callerWithRoles(roles);

                assertThatThrownBy(() -> access.requireMayDecide(requestedBy(REQUESTER_ID), decider())).isInstanceOf(AuthorizationRequestAccessDeniedException.class);
            }
        }
    }
}
