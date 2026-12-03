package com.red_escuela.backend.billing;

import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.discount.service.DiscountActorResolver;
import com.red_escuela.backend.billing.note.service.CreditNoteActorResolver;
import com.red_escuela.backend.billing.payment.service.PaymentActorResolver;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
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
class DirectorActorResolversTest {
    private static final CurrentPersonService PEOPLE = mock(CurrentPersonService.class);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    static Stream<Arguments> resolvers() {
        return Stream.of(
                Arguments.of("billing", (BooleanSupplier) new BillingActorResolver(PEOPLE)::currentActorIsDirector),
                Arguments.of("discount", (BooleanSupplier) new DiscountActorResolver(PEOPLE)::currentActorIsDirector),
                Arguments.of("payment", (BooleanSupplier) new PaymentActorResolver(PEOPLE)::currentActorIsDirector),
                Arguments.of("credit note", (BooleanSupplier) new CreditNoteActorResolver(PEOPLE)::currentActorIsDirector));
    }

    private static void callerWithRoles(String... roles) {
        String[] authorities = Arrays.stream(roles).map(role -> "ROLE_" + role).toArray(String[]::new);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("1", "n/a", AuthorityUtils.createAuthorityList(authorities)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("resolvers")
    void givenDirector_whenAskingIfActorIsDirector_thenIsTrue(String name, BooleanSupplier currentActorIsDirector) {
        callerWithRoles("DIRECTOR");

        assertThat(currentActorIsDirector.getAsBoolean()).isTrue();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("resolvers")
    void givenAnyRoleOtherThanDirector_whenAskingIfActorIsDirector_thenIsFalseWhateverTheGridGrants(String name, BooleanSupplier currentActorIsDirector) {
        List<String[]> nonDirectorCallers = List.of(
                new String[]{"ADMINISTRATIVO"}, new String[]{"SUBDIRECTOR", "ADMINISTRATIVO"}, new String[]{"PRECEPTOR"}, new String[]{"DOCENTE"}, new String[]{"PLATFORM_ADMIN"});

        for (String[] roles : nonDirectorCallers) {
            callerWithRoles(roles);

            assertThat(currentActorIsDirector.getAsBoolean()).as(String.join("+", roles)).isFalse();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("resolvers")
    void givenNoAuthentication_whenAskingIfActorIsDirector_thenIsFalse(String name, BooleanSupplier currentActorIsDirector) {
        SecurityContextHolder.clearContext();

        assertThat(currentActorIsDirector.getAsBoolean()).isFalse();
    }
}
