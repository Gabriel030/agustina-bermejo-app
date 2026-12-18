package com.red_escuela.backend.architecture;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class BillingRoleDecisionClassificationTest {

    private static final Path BILLING_ROOT = backendDirectory().resolve("src/main/java/com/red_escuela/backend/billing");

    private static final Pattern ROLE_DECISION = Pattern.compile(
            "\"ROLE_(DIRECTOR|ADMINISTRATIVO|SUBDIRECTOR)\"|AuthorizationRole\\.DIRECTOR|getAuthorities\\(\\)|isUserInRole|hasAuthority|"
                    + "AuthenticatedRoles\\.has\\(|"
                    + "@PreAuthorize\\(\"has(Any)?Role\\([^)]*'(DIRECTOR|SUBDIRECTOR|ADMINISTRATIVO|PRECEPTOR|DOCENTE)'");

    private static final Set<String> MONETARY_FIXED_TO_DIRECTOR = Set.of(
            "authorization/service/AuthorizationCallerAccess.java",
            "authorization/service/DirectorAuthorizationHandler.java",
            "payment/service/PaymentActorResolver.java");

    private static final Set<String> MONETARY_DIRECTOR_OR_SUBDIRECTOR = Set.of("configuration/service/BillingActorResolver.java");

    @Test
    void givenBillingSources_whenListingRoleBasedDecisions_thenEachOneIsClassifiedAsMonetaryFixedToDirectorOrDirectorOrSubdirector() throws IOException {
        Set<String> classified = new TreeSet<>(MONETARY_FIXED_TO_DIRECTOR);
        classified.addAll(MONETARY_DIRECTOR_OR_SUBDIRECTOR);

        assertThat(filesWithRoleDecisions()).containsExactlyElementsOf(classified);
    }

    @Test
    void givenDirectorOrSubdirectorDecisions_whenInspectingTheirSources_thenBothRolesAreAccepted() throws IOException {
        for (String source : MONETARY_DIRECTOR_OR_SUBDIRECTOR) {
            String content = Files.readString(BILLING_ROOT.resolve(source));

            assertThat(content).contains("\"DIRECTOR\"").contains("\"SUBDIRECTOR\"");
        }
    }

    @Test
    void givenSubdirectorAppliesDirectly_whenInspectingDelegatingResolvers_thenTheyAskTheSingleResolver() throws IOException {
        for (String resolver : List.of("discount/service/DiscountActorResolver.java", "note/service/CreditNoteActorResolver.java",
                "payment/service/PaymentActorResolver.java")) {
            assertThat(Files.readString(BILLING_ROOT.resolve(resolver))).contains("billingActorResolver.currentActorIsDirectorOrSubdirector()");
        }
    }

    @Test
    void givenGridGovernedBillingReads_whenInspectingTheirServices_thenNoRoleRuleStandsBehindTheGate() throws IOException {
        List<String> gridReadServices = List.of("advanceenrollmentfee/usecase/FindAdvanceEnrollmentFeeAlertsService.java");

        for (String service : gridReadServices) {
            assertThat(Files.readString(BILLING_ROOT.resolve(service))).doesNotContain("@PreAuthorize");
        }
    }

    private static Set<String> filesWithRoleDecisions() throws IOException {
        try (Stream<Path> files = Files.walk(BILLING_ROOT)) {
            return files.filter(path -> path.toString().endsWith(".java")).filter(BillingRoleDecisionClassificationTest::declaresRoleDecision)
                    .map(path -> BILLING_ROOT.relativize(path).toString().replace('\\', '/')).collect(Collectors.toCollection(TreeSet::new));
        }
    }

    private static Path backendDirectory() {
        try {
            Path testClasses = Path.of(BillingRoleDecisionClassificationTest.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return testClasses.getParent().getParent();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean declaresRoleDecision(Path file) {
        try {
            return Files.readAllLines(file).stream().anyMatch(line -> ROLE_DECISION.matcher(line).find());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
