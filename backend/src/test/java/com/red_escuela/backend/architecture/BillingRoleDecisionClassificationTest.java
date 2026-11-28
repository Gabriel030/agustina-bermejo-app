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
                    + "@PreAuthorize\\(\"has(Any)?Role\\([^)]*'(DIRECTOR|SUBDIRECTOR|ADMINISTRATIVO|PRECEPTOR|DOCENTE)'");

    private static final Set<String> MONETARY_FIXED_TO_DIRECTOR = Set.of(
            "authorization/service/AuthorizationCallerAccess.java",
            "authorization/service/DirectorAuthorizationHandler.java",
            "configuration/service/BillingActorResolver.java",
            "configuration/usecase/CancelScheduledConfigurationVersionService.java",
            "discount/service/DiscountActorResolver.java",
            "note/service/CreditNoteActorResolver.java",
            "payment/service/PaymentActorResolver.java");

    private static final Set<String> OUTSIDE_THE_GRID_WITH_ROLE_RULE = Set.of(
            "annualupfront/usecase/ViewAnnualUpfrontTermsService.java",
            "controller/PaymentPlanSelectionController.java",
            "controller/ProgramYearBillingTemplateController.java");

    @Test
    void givenBillingSources_whenListingRoleBasedDecisions_thenEachOneIsClassifiedAsMonetaryFixedToDirectorOrOutsideTheGrid() throws IOException {
        Set<String> classified = Stream.concat(MONETARY_FIXED_TO_DIRECTOR.stream(), OUTSIDE_THE_GRID_WITH_ROLE_RULE.stream()).collect(Collectors.toCollection(TreeSet::new));

        assertThat(filesWithRoleDecisions()).containsExactlyElementsOf(classified);
    }

    @Test
    void givenMonetaryAndOutsideTheGridGroups_whenComparing_thenNoFileIsInBoth() {
        assertThat(MONETARY_FIXED_TO_DIRECTOR).doesNotContainAnyElementsOf(OUTSIDE_THE_GRID_WITH_ROLE_RULE);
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
            return Files.readAllLines(file).stream().filter(line -> !line.contains("legacyRoles")).anyMatch(line -> ROLE_DECISION.matcher(line).find());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
