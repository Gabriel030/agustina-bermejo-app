package com.red_escuela.backend.billing;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-560")
class DirectApplicationRoleUsageTest {
    private static final Path BILLING_SOURCES = Path.of("src/main/java/com/red_escuela/backend/billing");
    private static final Set<String> DIRECTOR_ONLY_FILES = Set.of("PaymentActorResolver.java", "CashPaymentOperationRunner.java");

    @Test
    void givenBillingOperationsThatApplyDirectlyOrAskForAuthorization_whenDecidingWhoApplies_thenNoneUsesTheDirectorOnlyCheck() throws IOException {
        try (Stream<Path> files = Files.walk(BILLING_SOURCES)) {
            List<String> offenders = files.filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> !DIRECTOR_ONLY_FILES.contains(path.getFileName().toString()))
                    .filter(path -> contains(path, "currentActorIsDirector()"))
                    .map(Path::toString)
                    .toList();

            assertThat(offenders).isEmpty();
        }
    }

    @Test
    void givenAuthorizationFlows_whenDecidingWhoApplies_thenEveryOneAsksForDirectorOrSubdirector() throws IOException {
        List<String> flows = List.of("payment/service/RefundOperationRunner.java");

        for (String flow : flows) {
            assertThat(contains(BILLING_SOURCES.resolve(flow), "currentActorIsDirectorOrSubdirector()")).as(flow).isTrue();
        }
    }

    @Test
    void givenPricingAndConfigurationFlows_whenDecidingWhoApplies_thenEveryOneAsksThePermissionAndNoneAsksTheRole() throws IOException {
        List<String> flows = List.of("pricing/usecase/ProposePriceChangeService.java", "pricing/service/PriceChangeViolationsReader.java",
                "configuration/usecase/ProposeBillingConfigurationChangeService.java", "configuration/usecase/ValidateBillingConfigurationChangeService.java",
                "configuration/service/UpdateYearBillingConfigurationTransaction.java", "cohort/service/CreateProgramCohortTransaction.java",
                "cohort/service/UpdateCohortEntryFeeDiscountTransaction.java", "cohort/service/EnrollmentBillingTemplateChangePortAdapter.java");

        for (String flow : flows) {
            Path source = BILLING_SOURCES.resolve(flow);
            assertThat(contains(source, "currentActorAppliesPricingAndConfigurationWithoutApproval()")).as(flow).isTrue();
            assertThat(contains(source, "currentActorIsDirectorOrSubdirector()")).as(flow).isFalse();
        }
    }

    @Test
    void givenAdjustmentFlows_whenDecidingWhoApplies_thenEveryOneAsksThePermissionAndNoneAsksTheRole() throws IOException {
        List<String> flows = List.of("discount/service/DiscountActorResolver.java", "discount/service/DiscountDefinitionOperationRunner.java",
                "discount/service/StudentDiscountOperationRunner.java", "exemption/service/EnrollmentFeeExemptionAuthorizationPortAdapter.java",
                "note/service/CreditNoteActorResolver.java", "note/service/CreditNoteCommandFactory.java", "note/service/LaterChargesCancellationOnWithdrawal.java");

        for (String flow : flows) {
            Path source = BILLING_SOURCES.resolve(flow);
            assertThat(contains(source, "currentActorAppliesAdjustmentsWithoutApproval()")).as(flow).isTrue();
            assertThat(contains(source, "currentActorIsDirectorOrSubdirector()")).as(flow).isFalse();
        }
    }

    private static boolean contains(Path path, String text) {
        try {
            return Files.readString(path).contains(text);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
