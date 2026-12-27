package com.red_escuela.backend.billing;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-560")
class DirectApplicationRoleUsageTest {
    private static final Path BILLING_SOURCES = Path.of("src/main/java/com/red_escuela/backend/billing");

    @Test
    void givenBillingOperationsThatApplyDirectlyOrAskForAuthorization_whenDecidingWhoApplies_thenNoneAsksForTheRole() throws IOException {
        try (Stream<Path> files = Files.walk(BILLING_SOURCES)) {
            List<String> offenders = files.filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> contains(path, "currentActorIsDirector"))
                    .map(Path::toString)
                    .toList();

            assertThat(offenders).isEmpty();
        }
    }

    @Test
    void givenPricingAndConfigurationFlows_whenDecidingWhoApplies_thenEveryOneAsksThePermission() {
        assertEveryFlowAsks("currentActorAppliesPricingAndConfigurationWithoutApproval()", List.of(
                "pricing/usecase/ProposePriceChangeService.java", "pricing/service/PriceChangeViolationsReader.java",
                "configuration/usecase/ProposeBillingConfigurationChangeService.java", "configuration/usecase/ValidateBillingConfigurationChangeService.java",
                "configuration/service/UpdateYearBillingConfigurationTransaction.java", "cohort/service/CreateProgramCohortTransaction.java",
                "cohort/service/UpdateCohortEntryFeeDiscountTransaction.java", "cohort/service/EnrollmentBillingTemplateChangePortAdapter.java"));
    }

    @Test
    void givenAdjustmentFlows_whenDecidingWhoApplies_thenEveryOneAsksThePermission() {
        assertEveryFlowAsks("currentActorAppliesAdjustmentsWithoutApproval()", List.of(
                "discount/service/DiscountActorResolver.java", "discount/service/DiscountDefinitionOperationRunner.java",
                "discount/service/StudentDiscountOperationRunner.java", "exemption/service/EnrollmentFeeExemptionAuthorizationPortAdapter.java",
                "note/service/CreditNoteActorResolver.java", "note/service/CreditNoteCommandFactory.java", "note/service/LaterChargesCancellationOnWithdrawal.java"));
    }

    @Test
    void givenRefundAndDebtBlockFlows_whenDecidingWhoApplies_thenEveryOneAsksThePermission() {
        assertEveryFlowAsks("currentActorAppliesRefundsAndDebtBlocksWithoutApproval()", List.of(
                "payment/service/PaymentActorResolver.java", "debtblock/service/DebtBlockExceptionManager.java",
                "debtblock/service/GrantDebtBlockExceptionCommandFactory.java"));
        assertEveryFlowAsks("currentActorAppliesRefundsWithoutApproval()", List.of("payment/service/RefundOperationRunner.java"));
    }

    @Test
    void givenCashPaymentRegistration_whenDecidingWhoMayBackdate_thenItAsksTheDirectorOnlyPermission() {
        assertEveryFlowAsks("currentActorMayRegisterBackdatedCashPayments()", List.of("payment/service/CashPaymentOperationRunner.java"));
    }

    private static void assertEveryFlowAsks(String question, List<String> flows) {
        for (String flow : flows) {
            assertThat(contains(BILLING_SOURCES.resolve(flow), question)).as(flow).isTrue();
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
