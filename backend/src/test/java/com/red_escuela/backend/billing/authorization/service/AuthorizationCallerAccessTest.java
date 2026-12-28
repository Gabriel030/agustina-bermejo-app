package com.red_escuela.backend.billing.authorization.service;

import com.red_escuela.backend.billing.authorization.domain.AuthorizationInboxAccessDeniedException;
import com.red_escuela.backend.testsupport.PermissionGates;
import com.red_escuela.backend.billing.authorization.domain.AuthorizationRequest;
import com.red_escuela.backend.billing.authorization.domain.AuthorizationRequestAccessDeniedException;
import com.red_escuela.backend.billing.authorization.domain.OwnAuthorizationRequestDecisionException;
import com.red_escuela.backend.shared.permission.InMemoryPermissionPolicyStore;
import com.red_escuela.backend.shared.permission.PermissionGate;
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

    private final InMemoryPermissionPolicyStore store = new InMemoryPermissionPolicyStore();
    private final AuthorizationCallerAccess access = new AuthorizationCallerAccess(
            PermissionGates.withoutPersonExtensions(new PermissionSnapshotCache(store, Clock.systemUTC())));

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void useGrid(Map<String, Set<String>> grantsByRole) {
        Map<String, Set<String>> grants = new HashMap<>(grantsByRole);
        grants.putIfAbsent("DIRECTOR", Set.of(READ, DECIDE));
        store.replace(new PermissionSnapshot(grants));
    }

    private void callerWithRoles(String... roles) {
        String[] authorities = Arrays.stream(roles).map(role -> "ROLE_" + role).toArray(String[]::new);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(Long.toString(DECIDER_ID), "n/a", AuthorityUtils.createAuthorityList(authorities)));
    }

    private static AuthorizationRequest requestedBy(long personId) {
        AuthorizationRequest request = mock(AuthorizationRequest.class);
        when(request.getRequestedByPersonId()).thenReturn(personId);
        return request;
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
    void givenDirector_whenScopingTheInbox_thenSeesEveryRequest() {
        useGrid(administrativeReads());
        callerWithRoles("DIRECTOR");

        assertThat(access.scopeOfCurrentCaller().includes(requestedBy(REQUESTER_ID))).isTrue();
    }

    @Test
    void givenAdministrative_whenScopingTheInbox_thenSeesOnlyOwnRequests() {
        useGrid(administrativeReads());
        callerWithRoles("ADMINISTRATIVO");

        assertSeesOnlyOwnRequests();
    }

    @Test
    void givenSubdirector_whenScopingTheInbox_thenSeesOnlyOwnRequestsLikeAnAdministrative() {
        useGrid(administrativeReads());
        callerWithRoles("SUBDIRECTOR", "ADMINISTRATIVO");

        assertSeesOnlyOwnRequests();
    }

    @Test
    void givenDelegatedReader_whenScopingTheInbox_thenSeesOnlyOwnRequests() {
        useGrid(Map.of("ADMINISTRATIVO", Set.of(READ), "PRECEPTOR", Set.of(READ)));
        callerWithRoles("PRECEPTOR");

        assertSeesOnlyOwnRequests();
    }

    @Test
    void givenRoleWithoutTheReadGrant_whenScopingTheInbox_thenIsDenied() {
        useGrid(administrativeReads());
        callerWithRoles("PRECEPTOR");

        assertThatThrownBy(access::scopeOfCurrentCaller).isInstanceOf(AuthorizationInboxAccessDeniedException.class);
    }

    @Test
    void givenDirector_whenDecidingARequestOfSomeoneElse_thenIsAllowed() {
        useGrid(administrativeReads());
        callerWithRoles("DIRECTOR");

        access.requireMayDecide(requestedBy(REQUESTER_ID), DECIDER_ID);
    }

    @Test
    void givenDirector_whenDecidingOwnRequest_thenIsRefused() {
        useGrid(administrativeReads());
        callerWithRoles("DIRECTOR");

        assertThatThrownBy(() -> access.requireMayDecide(requestedBy(DECIDER_ID), DECIDER_ID)).isInstanceOf(OwnAuthorizationRequestDecisionException.class);
    }

    @Test
    void givenAdministrativeOrSubdirectorWithoutTheDecideGrant_whenDecidingARequest_thenIsRefused() {
        useGrid(preceptorDelegatedReadAndDecide());
        for (String[] roles : new String[][]{{"ADMINISTRATIVO"}, {"SUBDIRECTOR", "ADMINISTRATIVO"}}) {
            callerWithRoles(roles);

            assertThatThrownBy(() -> access.requireMayDecide(requestedBy(REQUESTER_ID), DECIDER_ID)).isInstanceOf(AuthorizationRequestAccessDeniedException.class);
        }
    }

    @Test
    void givenDelegateWithTheDecideGrant_whenDecidingARequestOfSomeoneElse_thenIsAllowed() {
        useGrid(preceptorDelegatedReadAndDecide());
        callerWithRoles("PRECEPTOR");

        access.requireMayDecide(requestedBy(REQUESTER_ID), DECIDER_ID);
    }

    @Test
    void givenDelegateWithTheDecideGrant_whenDecidingOwnRequest_thenIsRefused() {
        useGrid(preceptorDelegatedReadAndDecide());
        callerWithRoles("PRECEPTOR");

        assertThatThrownBy(() -> access.requireMayDecide(requestedBy(DECIDER_ID), DECIDER_ID)).isInstanceOf(OwnAuthorizationRequestDecisionException.class);
    }

    @Test
    void givenDelegateWithTheDecideGrant_whenScopingTheInbox_thenSeesEveryRequest() {
        useGrid(preceptorDelegatedReadAndDecide());
        callerWithRoles("PRECEPTOR");

        assertThat(access.scopeOfCurrentCaller().includes(requestedBy(REQUESTER_ID))).isTrue();
    }

    @Test
    void givenRoleNamedDirectorWithoutTheDecideGrant_whenDecidingARequest_thenIsRefused() {
        store.replace(new PermissionSnapshot(Map.of("DIRECTOR", Set.of(READ))));
        callerWithRoles("DIRECTOR");

        assertThatThrownBy(() -> access.requireMayDecide(requestedBy(REQUESTER_ID), DECIDER_ID)).isInstanceOf(AuthorizationRequestAccessDeniedException.class);
    }
}
