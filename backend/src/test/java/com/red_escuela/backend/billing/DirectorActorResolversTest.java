package com.red_escuela.backend.billing;

import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.discount.service.DiscountActorResolver;
import com.red_escuela.backend.billing.note.service.CreditNoteActorResolver;
import com.red_escuela.backend.billing.payment.service.PaymentActorResolver;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

@Tag("D-114")
@Tag("D-217")
@Tag("D-560")
class DirectorActorResolversTest {
    private static final CurrentActorFinder PEOPLE = mock(CurrentActorFinder.class);
    private static final BillingActorResolver BILLING = new BillingActorResolver(PEOPLE, mock(PermissionGate.class));

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    static Stream<Arguments> resolvers() {
        return Stream.of(
                Arguments.of("billing", (BooleanSupplier) BILLING::currentActorIsDirectorOrSubdirector),
                Arguments.of("discount", (BooleanSupplier) new DiscountActorResolver(PEOPLE, BILLING)::currentActorIsDirectorOrSubdirector),
                Arguments.of("payment", (BooleanSupplier) new PaymentActorResolver(PEOPLE, BILLING)::currentActorIsDirectorOrSubdirector),
                Arguments.of("credit note", (BooleanSupplier) new CreditNoteActorResolver(PEOPLE, BILLING)::currentActorIsDirectorOrSubdirector));
    }

    private static void callerWithRoles(String... roles) {
        String[] authorities = Arrays.stream(roles).map(role -> "ROLE_" + role).toArray(String[]::new);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("1", "n/a", AuthorityUtils.createAuthorityList(authorities)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("resolvers")
    void givenDirectorOrSubdirector_whenAskingIfActorAppliesDirectly_thenIsTrue(String name, BooleanSupplier appliesDirectly) {
        for (String[] roles : List.of(new String[]{"DIRECTOR"}, new String[]{"SUBDIRECTOR", "ADMINISTRATIVO"}, new String[]{"SUBDIRECTOR"})) {
            callerWithRoles(roles);

            assertThat(appliesDirectly.getAsBoolean()).as(String.join("+", roles)).isTrue();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("resolvers")
    void givenAnyRoleOtherThanDirectorOrSubdirector_whenAskingIfActorAppliesDirectly_thenIsFalseWhateverTheGridGrants(String name, BooleanSupplier appliesDirectly) {
        List<String[]> delegatedCallers = List.of(new String[]{"ADMINISTRATIVO"}, new String[]{"PRECEPTOR"}, new String[]{"DOCENTE"}, new String[]{"PLATFORM_ADMIN"});

        for (String[] roles : delegatedCallers) {
            callerWithRoles(roles);

            assertThat(appliesDirectly.getAsBoolean()).as(String.join("+", roles)).isFalse();
        }
    }

    @org.junit.jupiter.api.Test
    void givenSubdirector_whenAskingIfCashPaymentActorIsDirector_thenIsFalseBecauseBackdatingStaysDirectorOnly() {
        callerWithRoles("SUBDIRECTOR", "ADMINISTRATIVO");

        assertThat(new PaymentActorResolver(PEOPLE, BILLING).currentActorIsDirector()).isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("resolvers")
    void givenNoAuthentication_whenAskingIfActorAppliesDirectly_thenIsFalse(String name, BooleanSupplier appliesDirectly) {
        SecurityContextHolder.clearContext();

        assertThat(appliesDirectly.getAsBoolean()).isFalse();
    }
}
