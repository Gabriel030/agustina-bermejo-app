package com.red_escuela.backend.architecture;

import com.red_escuela.backend.shared.time.RawNowRule;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.red_escuela.backend.testsupport.ImportedApplicationClasses;
import com.tngtech.archunit.library.freeze.FreezingArchRule;
import com.red_escuela.backend.architecture.fixture.billing.configuration.entity.FixtureEntity;
import jakarta.persistence.Entity;
import org.junit.jupiter.api.Tag;
import org.springframework.scheduling.annotation.Scheduled;
import org.junit.jupiter.api.Test;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ArchitectureTest {

    private static final JavaClasses MAIN_CLASSES = RawNowRule.importMainClasses();

    @Test
    void entitiesAndDtosHaveNoPrimitiveMoneyPercentOrGradeFields() {
        FreezingArchRule.freeze(ArchitectureRules.noPrimitiveMoneyPercentOrGradeFields("..entity..", "..dto..")).check(MAIN_CLASSES);
    }

    @Test
    void primitiveMoneyRuleDetectsViolations() {
        JavaClasses fixture = ImportedApplicationClasses.fixturesIn(ArchitectureRules.ROOT + ".architecture.fixture");

        assertThatThrownBy(() -> ArchitectureRules.noPrimitiveMoneyPercentOrGradeFields("..dto..").check(fixture))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("PrimitiveMoneyFixture.amount")
                .hasMessageContaining("never BigDecimal/Double/Float")
                .hasMessageNotContaining("PrimitiveMoneyFixture.quantity");
    }

    @Test
    void percentageDtoFieldsEndWithPercentOrRate() {
        ArchitectureRules.percentageDtoFieldsEndWithPercentOrRate("..dto..").check(MAIN_CLASSES);
    }

    @Test
    void sharedDoesNotDependOnFeatures() {
        ArchitectureRules.sharedDoesNotDependOnFeatures().check(MAIN_CLASSES);
    }

    @Test
    void useCaseServicesAreAnnotated() {
        ArchitectureRules.useCaseServicesAreAnnotated().check(MAIN_CLASSES);
    }

    @Test
    void plainServicesAreNotUseCases() {
        ArchitectureRules.plainServicesAreNotUseCases().check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-051")
    void invoicesAreIssuedOnlyByInvoiceIssuingService() {
        ArchitectureRules.invoicesAreIssuedOnlyByInvoiceIssuingService().check(MAIN_CLASSES);
    }

    @Test
    @Tag("B2-33")
    @Tag("D-127")
    void invoicesAreCancelledOnlyThroughTheCancellationOperation() {
        ArchitectureRules.invoicesAreCancelledOnlyThroughTheCancellationOperation().check(MAIN_CLASSES);
    }

    @Test
    @Tag("B2-33")
    @Tag("D-127")
    void cancellationApplicationsAreBuiltOnlyByTheCancellationOperation() {
        ArchitectureRules.cancellationApplicationsAreBuiltOnlyByTheCancellationOperation().check(MAIN_CLASSES);
    }

    @Test
    @Tag("B2-33")
    @Tag("D-127")
    void cancellationApplicationRuleDetectsABackdoorInTheNoteServicePackage() {
        assertThatThrownBy(() -> ArchitectureRules.cancellationApplicationsAreBuiltOnlyByTheCancellationOperation().check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("NoteServiceBackdoorFixture");
    }

    @Test
    @Tag("D-375")
    void lateFeeCorrectionRuleDetectsAShortcutToTheIssuer() {
        assertThatThrownBy(() -> ArchitectureRules.lateFeeCorrectionCreditNotesAreIssuedOnlyByTheirOperation().check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("LateFeeCorrectionShortcutFixture");
    }

    @Test
    @Tag("B2-33")
    @Tag("D-127")
    void cancellationRuleDetectsABackdoor() {
        assertThatThrownBy(() -> ArchitectureRules.invoicesAreCancelledOnlyThroughTheCancellationOperation().check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("CancellationBackdoorFixture");
    }

    @Test
    void invoicePaymentAllocationIsCalledOnlyByTheInvoiceAndPaymentPackages() {
        ArchitectureRules.invoicePaymentAllocationIsCalledOnlyByTheInvoiceAndPaymentPackages().check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-051")
    void monthlyInvoicePlannersDependOnlyOnPlanningPoliciesAndDomain() {
        ArchitectureRules.monthlyInvoicePlannersDependOnlyOnPlanningPoliciesAndDomain().check(MAIN_CLASSES);
        assertThatThrownBy(() -> ArchitectureRules.monthlyInvoicePlannersDependOnlyOnPlanningPoliciesAndDomain().check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("LoggingFixtureMonthlyInvoicePlanner");
    }

    @Test
    @Tag("D-142")
    @Tag("D-296")
    void enrollmentLifecycleNeverWritesBillingMoney() {
        ArchitectureRules.enrollmentLifecycleNeverWritesBillingMoney().check(MAIN_CLASSES);
        assertThatThrownBy(() -> ArchitectureRules.enrollmentLifecycleNeverWritesBillingMoney().check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("WithdrawalWritingBillingFixture");
    }

    @Test
    @Tag("C-21")
    @Tag("D-142")
    @Tag("D-314")
    void enrollmentReadsStudentDebtOnlyThroughTheDebtGuard() {
        ArchitectureRules.enrollmentReadsStudentDebtOnlyThroughTheDebtGuard().check(MAIN_CLASSES);
        assertThatThrownBy(() -> ArchitectureRules.enrollmentReadsStudentDebtOnlyThroughTheDebtGuard().check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("DebtReadingFixture");
    }

    @Test
    @Tag("D-051")
    void policiesAndPlannersArePure() {
        ArchitectureRules.policiesArePure().check(MAIN_CLASSES);
    }

    @Test
    void attendanceCountsAreReadOnlyByTheAttendanceStandingReader() {
        ArchitectureRules.attendanceCountsAreReadOnlyByTheAttendanceStandingReader().check(MAIN_CLASSES);
    }

    @Test
    void attendanceCountRuleDetectsCountingOutsideTheReader() {
        JavaClasses fixture = ImportedApplicationClasses.fixturesIn(ArchitectureRules.ROOT + ".architecture.fixture.attendance");

        assertThatThrownBy(() -> ArchitectureRules.attendanceCountsAreReadOnlyByTheAttendanceStandingReader().check(fixture))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("StrayAbsenceCountingFixture.countWithStatuses")
                .hasMessageContaining("StrayAbsenceCountingFixture.countWithQuery")
                .hasMessageContaining("StrayAbsenceCountingFixture.countWithStatusFlag");
    }

    @Test
    void issuanceRulesDetectViolations() {
        JavaClasses fixture = ImportedApplicationClasses.fixturesIn(ArchitectureRules.ROOT + ".architecture.fixture");

        assertThatThrownBy(() -> ArchitectureRules.invoicesAreIssuedOnlyByInvoiceIssuingService().check(fixture))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("InvoiceIssuingFixture");
        assertThatThrownBy(() -> ArchitectureRules.invoicePaymentAllocationIsCalledOnlyByTheInvoiceAndPaymentPackages().check(fixture))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("InvoiceIssuingFixture");
        assertThatThrownBy(() -> ArchitectureRules.policiesArePure().check(fixture))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("ImpurePolicyFixture");
    }

    private static final String FIXTURE_V2 = ArchitectureRules.ROOT + ".architecture.fixture.billing.configuration";

    private static JavaClasses fixtureClasses() {
        return ImportedApplicationClasses.fixturesIn(ArchitectureRules.ROOT + ".architecture.fixture");
    }

    @Test
    void regularCourseworkMethodsAreNamedByWhatTheyAnswer() {
        ArchitectureRules.regularCourseworkMethodsAreNotCalledIsRegular().check(MAIN_CLASSES);
        assertThatThrownBy(() -> ArchitectureRules.regularCourseworkMethodsAreNotCalledIsRegular().check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("isRegular")
                .hasMessageContaining("hasActiveEnrollment");
    }

    @Test
    void institutionalRegularityRulesAreNamedInstitutional() {
        ArchitectureRules.institutionalRegularityRulesKeepTheirInstitutionalName().check(MAIN_CLASSES);
        assertThatThrownBy(() -> ArchitectureRules.institutionalRegularityRulesKeepTheirInstitutionalName().check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("RegularityRule");
    }

    @Test
    @Tag("D-051")
    void businessExceptionsAreThrownOnlyByPolicyEvaluation() {
        ArchitectureRules.businessExceptionsAreThrownOnlyByPolicyEvaluation(ArchitectureRules.V2_BILLING_PACKAGES).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-051")
    void businessExceptionsRuleDetectsAThrowOutsideAPolicy() {
        assertThatThrownBy(() -> ArchitectureRules.businessExceptionsAreThrownOnlyByPolicyEvaluation(FIXTURE_V2 + "..").check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("ServiceThrowingABusinessExceptionFixture");
    }

    @Test
    @Tag("D-051")
    void useCasesDependOnlyOnPortsRepositoriesAndPolicies() {
        for (String subdomain : ArchitectureRules.V2_BILLING_SUBDOMAINS) {
            ArchitectureRules.useCasesDependOnlyOnPortsRepositoriesAndPolicies(subdomain).check(MAIN_CLASSES);
        }
    }

    @Test
    @Tag("D-051")
    void useCaseDependencyRuleDetectsAnEntityDependency() {
        assertThatThrownBy(() -> ArchitectureRules.useCasesDependOnlyOnPortsRepositoriesAndPolicies(FIXTURE_V2).check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("UseCaseDependingOnAnEntityFixture");
    }

    @Test
    @Tag("D-173")
    void billingUseCasesMayDependOnSubdomainServicesButNotOnSubdomainExceptions() {
        String billingFixtures = ArchitectureRules.ROOT + ".architecture.fixture.billing";
        assertThatThrownBy(() -> ArchitectureRules.useCasesDependOnlyOnPortsRepositoriesAndPolicies(billingFixtures).check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("UseCaseUsingSubdomainExceptionFixture")
                .hasMessageNotContaining("UseCaseUsingSubdomainServiceFixture");
    }

    @Test
    @Tag("D-051")
    @Tag("D-173")
    void subdomainsDoNotUseOtherSubdomainRepositories() {
        for (String subdomain : ArchitectureRules.V2_BILLING_SUBDOMAINS) {
            ArchitectureRules.subdomainsDoNotUseOtherSubdomainRepositories(subdomain).check(MAIN_CLASSES);
        }
    }

    @Test
    @Tag("D-051")
    @Tag("D-173")
    void subdomainRepositoryRuleDetectsTheDependencyAndAllowsItsOwnRepository() {
        assertThatThrownBy(() -> ArchitectureRules.subdomainsDoNotUseOtherSubdomainRepositories(FIXTURE_V2).check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("ServiceUsingAnotherSubdomainRepositoryFixture")
                .hasMessageNotContaining("ServiceThrowingABusinessExceptionFixture");
    }

    @Test
    @Tag("D-051")
    void billingV2EntitiesHaveNoPublicSetters() {
        ArchitectureRules.billingV2EntitiesHaveNoPublicSetters(Entity.class, ArchitectureRules.V2_BILLING_PACKAGES).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-051")
    void entitySetterRuleDetectsASetterAndIgnoresCleanEntities() {
        assertThatThrownBy(() -> ArchitectureRules.billingV2EntitiesHaveNoPublicSetters(FixtureEntity.class, FIXTURE_V2 + "..").check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("EntityWithSetterAndMoneyFixture.setId")
                .hasMessageNotContaining("CleanEntityFixture");
    }

    @Test
    @Tag("D-051")
    void everyPolicyDeclaresItsRule() {
        ArchitectureRules.everyPolicyDeclaresItsRule().check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-051")
    void policyRuleDetectsAMissingOrEmptyDeclaration() {
        assertThatThrownBy(() -> ArchitectureRules.everyPolicyDeclaresItsRule().check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("PolicyWithoutRuleFixture is not annotated with @PolicyRule")
                .hasMessageContaining("PolicyWithEmptyRuleFixture has an empty @PolicyRule");
    }

    @Test
    @Tag("D-051")
    void policiesInTheConfigurationSubdomainArePure() {
        assertThatThrownBy(() -> ArchitectureRules.policiesArePure().check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("SpringDependentPolicyFixture");
    }

    @Test
    @Tag("D-178")
    @Tag("D-183")
    void asyncProcessingIsNotUsedInEnrollmentAndOnlyInBillingPostListeners() {
        ArchitectureRules.asyncProcessingIsNotUsedInEnrollmentAndOnlyInBillingPostListeners(ArchitectureRules.ROOT + ".enrollment", ArchitectureRules.ROOT + ".billing")
                .check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-178")
    @Tag("D-183")
    void asyncRuleDetectsEnrollmentAndNonListenerBillingClasses() {
        String fixtureRoot = ArchitectureRules.ROOT + ".architecture.fixture";

        assertThatThrownBy(() -> ArchitectureRules.asyncProcessingIsNotUsedInEnrollmentAndOnlyInBillingPostListeners(fixtureRoot + ".enrollment", fixtureRoot + ".billing.operation")
                .check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("AsyncEnrollmentFixture")
                .hasMessageContaining("AsyncBillingServiceFixture")
                .hasMessageNotContaining("AllowedPostListener");
    }

    @Test
    @Tag("D-178")
    void domainEventsCarryNoEntities() {
        ArchitectureRules.domainEventsCarryNoEntities(Entity.class).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-178")
    void domainEventRuleDetectsEntityFields() {
        assertThatThrownBy(() -> ArchitectureRules.domainEventsCarryNoEntities(FixtureEntity.class).check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("EntityCarryingEventFixture")
                .hasMessageNotContaining("FlatEventFixture");
    }

    @Test
    @Tag("D-051")
    void academicStructureDoesNotDependOnBilling() {
        ArchitectureRules.academicStructureDoesNotDependOnBilling().check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-051")
    void academicStructureRuleDetectsABillingDependency() {
        JavaClasses academicStructureToBilling = new ClassFileImporter()
                .importClasses(com.red_escuela.backend.academicstructure.AcademicStructureBillingDependencyFixture.class);

        assertThatThrownBy(() -> ArchitectureRules.academicStructureDoesNotDependOnBilling().check(academicStructureToBilling))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("AcademicStructureBillingDependencyFixture");
    }

    @Test
    @Tag("D-051")
    @Tag("D-171")
    void persistedBillingAmountsAreNonNegative() {
        ArchitectureRules.persistedBillingAmountsAreNonNegative(Entity.class, ArchitectureRules.V2_BILLING_PACKAGES).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-051")
    @Tag("D-171")
    void moneyFieldRuleDetectsAnEntityWithPlainMoney() {
        assertThatThrownBy(() -> ArchitectureRules.persistedBillingAmountsAreNonNegative(FixtureEntity.class, FIXTURE_V2 + "..").check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("EntityWithSetterAndMoneyFixture.amount")
                .hasMessageNotContaining("CleanEntityFixture");
    }

    private static final String INVOICE_CLASS = "com.red_escuela.backend.billing.invoice.domain.Invoice";
    private static final String INVOICE_FACTORY_CLASS = "com.red_escuela.backend.billing.invoice.domain.InvoiceFactory";
    private static final String DOCUMENT_MACHINE_CLASS = "com.red_escuela.backend.billing.invoice.domain.InvoiceDocumentStatusStateMachine";
    private static final String PAYMENT_MACHINE_CLASS = "com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatusStateMachine";
    private static final String STATUS_FIXTURE_CLASS = "com.red_escuela.backend.architecture.fixture.billing.invoice.StatusAggregateFixture";

    @Test
    @Tag("D-051")
    void invoicesAreCreatedOnlyByInvoiceFactory() {
        ArchitectureRules.invoicesAreCreatedOnlyByInvoiceFactory(INVOICE_CLASS, INVOICE_FACTORY_CLASS).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-051")
    void invoiceCreationRuleDetectsADraftCreatedOutsideTheFactory() {
        JavaClasses fixture = new ClassFileImporter()
                .importClasses(com.red_escuela.backend.billing.invoice.domain.InvoiceDraftCreatingFixture.class);

        assertThatThrownBy(() -> ArchitectureRules.invoicesAreCreatedOnlyByInvoiceFactory(INVOICE_CLASS, INVOICE_FACTORY_CLASS).check(fixture))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("InvoiceDraftCreatingFixture");
    }

    private static final String PAYMENT_CLASS = "com.red_escuela.backend.billing.payment.domain.Payment";
    private static final String PAYMENT_STATUS_MACHINE_CLASS = "com.red_escuela.backend.billing.payment.domain.PaymentStatusStateMachine";
    private static final String PAYMENT_V2_REPOSITORY_CLASS = "com.red_escuela.backend.billing.payment.repository.PaymentRepository";
    private static final String FIXTURE_PAYMENT_GATEWAY = ArchitectureRules.ROOT + ".architecture.fixture.billing.payment";
    private static final java.util.Set<String> FROZEN_MERCADO_PAGO_CLASSES = java.util.Set.of(
            "com.red_escuela.backend.billing.infrastructure.SdkMercadoPagoPaymentFetcher",
            "com.red_escuela.backend.billing.usecase.paymentgateway.CreateMpPreferenceService");

    @Test
    @Tag("D-082")
    void paymentStatusChangesOnlyThroughItsTransitionTable() {
        ArchitectureRules.statusFieldIsWrittenOnlyThroughItsTransitionTable(PAYMENT_CLASS, "status", "changeStatus", PAYMENT_STATUS_MACHINE_CLASS).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-159")
    void refundStatusChangesOnlyThroughItsTransitionTable() {
        ArchitectureRules.statusFieldIsWrittenOnlyThroughItsTransitionTable("com.red_escuela.backend.billing.payment.domain.Refund", "status", "changeStatus",
                "com.red_escuela.backend.billing.payment.domain.RefundStatusStateMachine").check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-082")
    void paymentsArePersistedOnlyByOperations() {
        ArchitectureRules.economicStateIsPersistedOnlyByOperations(PAYMENT_V2_REPOSITORY_CLASS, com.red_escuela.backend.billing.operation.BillingOperation.class).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-082")
    void gatewaySpecificCodeStaysInItsAdapter() {
        ArchitectureRules.gatewaySpecificCodeStaysInItsAdapter("com.mercadopago..", "com.red_escuela.backend.billing.payment.gateway.mercadopago..", FROZEN_MERCADO_PAGO_CLASSES).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-082")
    void gatewayAdapterRuleDetectsAProviderSdkUsedOutsideItsAdapterAndAllowsItInside() {
        assertThatThrownBy(() -> ArchitectureRules.gatewaySpecificCodeStaysInItsAdapter("com.mercadopago..", FIXTURE_PAYMENT_GATEWAY + ".mercadopago..", java.util.Set.of()).check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("StrayMercadoPagoUserFixture")
                .hasMessageNotContaining("InsideAdapterFixture");
    }

    @Test
    @Tag("D-051")
    void statusChangesOnlyThroughTransitionTables() {
        ArchitectureRules.statusFieldIsWrittenOnlyThroughItsTransitionTable(INVOICE_CLASS, "documentStatus", "changeDocumentStatus", DOCUMENT_MACHINE_CLASS).check(MAIN_CLASSES);
        ArchitectureRules.statusFieldIsWrittenOnlyThroughItsTransitionTable(INVOICE_CLASS, "paymentStatus", "changePaymentStatus", PAYMENT_MACHINE_CLASS).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-051")
    void transitionTableRuleDetectsAWriteOutsideTheTransitionMethodAndAMethodThatSkipsTheMachine() {
        assertThatThrownBy(() -> ArchitectureRules.statusFieldIsWrittenOnlyThroughItsTransitionTable(
                STATUS_FIXTURE_CLASS, "status", "changeStatus", DOCUMENT_MACHINE_CLASS).check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("rogueWrite")
                .hasMessageContaining("StatusAggregateFixture.changeStatus does not call")
                .hasMessageNotContaining("StatusAggregateFixture.changeStatus()");
    }

    @Test
    @Tag("D-051")
    void billingV2DoesNotDependOnLegacyBilling() {
        ArchitectureRules.billingV2DoesNotDependOnLegacyBilling("..billing.invoice..", "..billing.account..", "..billing.note..").check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-051")
    void legacyDependencyRuleDetectsAV2ClassUsingLegacyBilling() {
        assertThatThrownBy(() -> ArchitectureRules.billingV2DoesNotDependOnLegacyBilling(ArchitectureRules.ROOT + ".architecture.fixture.billing.invoice..").check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("LegacyBillingDependingFixture");
    }

    private static final String ENTRY_CLASS = "com.red_escuela.backend.billing.account.domain.CurrentAccountEntry";
    private static final String ENTRY_REPOSITORY_CLASS = "com.red_escuela.backend.billing.account.repository.CurrentAccountEntryRepository";
    private static final String ACCOUNT_REPOSITORY_CLASS = "com.red_escuela.backend.billing.account.repository.StudentCurrentAccountRepository";
    private static final String ACCOUNT_SERVICE_CLASS = "com.red_escuela.backend.billing.account.service.StudentCurrentAccountService";
    private static final String INVOICE_REPOSITORY_CLASS = "com.red_escuela.backend.billing.invoice.repository.InvoiceRepository";

    @Test
    @Tag("D-094")
    @Tag("D-051")
    void paymentAllocationsAreAppendOnly() {
        ArchitectureRules.paymentAllocationsAreAppendOnly("com.red_escuela.backend.billing.account.domain.PaymentAllocation",
                "com.red_escuela.backend.billing.account.repository.PaymentAllocationRepository").check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-144")
    void currentAccountEntriesAreAppendOnly() {
        ArchitectureRules.currentAccountEntriesAreAppendOnly(ENTRY_CLASS, ENTRY_REPOSITORY_CLASS, ACCOUNT_REPOSITORY_CLASS, "insertStudentCurrentAccountIfAbsent").check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-144")
    void appendOnlyRuleDetectsMutationAndDeletion() {
        assertThatThrownBy(() -> ArchitectureRules.currentAccountEntriesAreAppendOnly(
                FIXTURE_LEDGER + ".MutableEntryFixture", FIXTURE_LEDGER + ".DeletingEntryRepositoryFixture", FIXTURE_LEDGER + ".ModifyingAccountRepositoryFixture",
                "insertStudentCurrentAccountIfAbsent").check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("MutableEntryFixture.changeConcept")
                .hasMessageContaining("DeletingEntryRepositoryFixture.deleteById")
                .hasMessageContaining("ModifyingAccountRepositoryFixture.resetBalance")
                .hasMessageNotContaining("getConcept")
                .hasMessageNotContaining("insertStudentCurrentAccountIfAbsent");
    }

    @Test
    @Tag("D-144")
    void economicStateIsPersistedOnlyByOperations() {
        ArchitectureRules.economicStateIsPersistedOnlyByOperations(INVOICE_REPOSITORY_CLASS, com.red_escuela.backend.billing.operation.BillingOperation.class).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-244")
    void debitNotesAreIssuedOnlyThroughOperations() {
        ArchitectureRules.debitNotesAreIssuedOnlyThroughOperations(com.red_escuela.backend.billing.operation.BillingOperation.class).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-144")
    void currentAccountIsWrittenOnlyThroughItsService() {
        ArchitectureRules.currentAccountIsWrittenOnlyThroughItsService(ACCOUNT_SERVICE_CLASS, ACCOUNT_REPOSITORY_CLASS, ENTRY_REPOSITORY_CLASS).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-144")
    void currentAccountServiceIsCalledOnlyByOperations() {
        ArchitectureRules.currentAccountServiceIsCalledOnlyByOperations(ACCOUNT_SERVICE_CLASS, com.red_escuela.backend.billing.operation.BillingOperation.class).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-291")
    void lateFeeAnnulmentRuleDetectsAShortcutOutsideTheCancellation() {
        assertThatThrownBy(() -> ArchitectureRules.lateFeeAnnulmentOnCancellationIsCalledOnlyByTheCancellationOperation().check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("LateFeeAnnulmentShortcutFixture");
    }

    @Test
    @Tag("D-291")
    void lateFeeAnnulmentOnCancellationIsCalledOnlyByTheCancellationOperation() {
        ArchitectureRules.lateFeeAnnulmentOnCancellationIsCalledOnlyByTheCancellationOperation().check(MAIN_CLASSES);
    }

    @Test
    void approvedSubjectsAreReadOnlyThroughTheApprovalLookup() {
        ArchitectureRules.approvedSubjectsAreReadOnlyThroughTheApprovalLookup().check(MAIN_CLASSES);
    }

    @Test
    void approvalLookupRuleDetectsAReaderThatBypassesThePort() {
        assertThatThrownBy(() -> ArchitectureRules.approvedSubjectsAreReadOnlyThroughTheApprovalLookup().check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("ApprovedSubjectsBypassFixture");
    }

    @Test
    @Tag("D-375")
    void lateFeeCorrectionCreditNotesAreIssuedOnlyByTheirOperation() {
        ArchitectureRules.lateFeeCorrectionCreditNotesAreIssuedOnlyByTheirOperation().check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-144")
    void writeRulesDetectCallersThatAreNotOperations() {
        assertThatThrownBy(() -> ArchitectureRules.economicStateIsPersistedOnlyByOperations(INVOICE_REPOSITORY_CLASS, com.red_escuela.backend.architecture.fixture.billing.ledger.FixtureOperation.class).check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("UnauthorizedInvoiceSaverFixture")
                .hasMessageNotContaining("AuthorizedOperationFixture");
        assertThatThrownBy(() -> ArchitectureRules.currentAccountIsWrittenOnlyThroughItsService(ACCOUNT_SERVICE_CLASS, ACCOUNT_REPOSITORY_CLASS, ENTRY_REPOSITORY_CLASS).check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("UnauthorizedAccountWriterFixture")
                .hasMessageNotContaining("AuthorizedOperationFixture");
        assertThatThrownBy(() -> ArchitectureRules.currentAccountServiceIsCalledOnlyByOperations(ACCOUNT_SERVICE_CLASS, com.red_escuela.backend.architecture.fixture.billing.ledger.FixtureOperation.class).check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("UnauthorizedRecorderFixture")
                .hasMessageNotContaining("AuthorizedOperationFixture");
    }

    @Test
    @Tag("D-144")
    void theAccountServiceRuleAlsoCoversTheAllocationOfCredit() {
        assertThatThrownBy(() -> ArchitectureRules.currentAccountServiceIsCalledOnlyByOperations(ACCOUNT_SERVICE_CLASS, com.red_escuela.backend.architecture.fixture.billing.ledger.FixtureOperation.class).check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("UnauthorizedAllocatorFixture.allocate");
    }

    @Test
    @Tag("D-144")
    void thePaymentBridgeExemptionCoversOnlyItsOwnMethods() {
        String bridge = "com.red_escuela.backend.architecture.fixture.billing.ledger.BridgeOverreachFixture";
        assertThatThrownBy(() -> ArchitectureRules.methodIsCalledOnlyBy(ACCOUNT_SERVICE_CLASS, name -> name.startsWith("record"), ACCOUNT_SERVICE_CLASS,
                com.red_escuela.backend.architecture.fixture.billing.ledger.FixtureOperation.class, "recording of an account entry",
                bridge, java.util.Set.of("recordPaymentReceivedCredit")).check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("BridgeOverreachFixture.recordWhatTheBridgeMayNotRecord")
                .hasMessageNotContaining("BridgeOverreachFixture.recordWhatTheBridgeMayRecord");
    }

    private static final String FIXTURE_LEDGER = ArchitectureRules.ROOT + ".architecture.fixture.billing.ledger";

    private static java.util.Set<String> frozenLegacyBillingClasses() throws java.io.IOException {
        try (var in = ArchitectureTest.class.getResourceAsStream("/billing-legacy-classes.txt")) {
            return new java.util.HashSet<>(java.util.Arrays.asList(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\\R")));
        }
    }

    @Test
    @Tag("D-173")
    void billingClassesLiveInTheirSubdomainFolders() throws java.io.IOException {
        ArchitectureRules.billingClassesLiveInTheirSubdomainFolders(ArchitectureRules.ROOT + ".billing", frozenLegacyBillingClasses()).check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-173")
    void subdomainFoldersRuleDetectsAMisplacedClassAndANewLegacyClass() {
        assertThatThrownBy(() -> ArchitectureRules.billingClassesLiveInTheirSubdomainFolders(ArchitectureRules.ROOT + ".architecture.fixture.billing", java.util.Set.of()).check(fixtureClasses()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("MisplacedBillingClassFixture")
                .hasMessageContaining("NewLegacyEntityFixture");
    }

    @Test
    @Tag("D-288")
    void collectionsStepsHaveNoCronOfTheirOwn() {
        noMethods()
                .that().areDeclaredInClassesThat().resideInAPackage("..billing.collections..")
                .should().beAnnotatedWith(Scheduled.class)
                .because("the nightly pipeline calls each collections step; no collections class has a cron of its own")
                .check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-339")
    void overdueContactSegmentImplementsThePublicStudentSegmentInterface() {
        classes()
                .that().haveFullyQualifiedName("com.red_escuela.backend.billing.collections.service.OverdueContactSegment")
                .should().implement("com.red_escuela.backend.billing.api.StudentSegment")
                .because("the contact list is the first reusable segment of the campaigns and exposes it through the public billing api")
                .check(MAIN_CLASSES);
        classes()
                .that().haveFullyQualifiedName("com.red_escuela.backend.billing.api.StudentSegment")
                .should().beInterfaces()
                .check(MAIN_CLASSES);
    }

    @Test
    @Tag("D-339")
    void noCampaignClassExistsOutsideTheCrmCampaignModule() {
        noClasses()
                .that().resideOutsideOfPackage("com.red_escuela.backend.crm.campaign..")
                .should().haveSimpleNameContaining("Campaign")
                .because("the campaigns of epic 12 are not implemented by the contact list (D-339); the CRM campaigns of epic 57 live in crm.campaign")
                .check(MAIN_CLASSES);
    }

    @Test
    void billingControllersDeclareRequiresModule() {
        ArchitectureRules.billingControllersDeclareRequiresModule(ArchitectureRules.ROOT + ".billing..").check(MAIN_CLASSES);
    }

    @Test
    void controllerGuardRuleDetectsUnguardedControllersAndAllowsGuardedOnes() {
        assertThatThrownBy(() -> ArchitectureRules.billingControllersDeclareRequiresModule(GUARD_FIXTURE_ROOT + "..").check(guardFixtures()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("UnguardedControllerFixture")
                .hasMessageContaining("PartlyGuardedControllerFixture")
                .hasMessageNotContaining("ClassGuardedControllerFixture")
                .hasMessageNotContaining("MethodGuardedControllerFixture");
    }

    @Test
    void billingJobsAndListenersDeclareRequiresModule() {
        ArchitectureRules.billingJobsAndListenersDeclareRequiresModule(ArchitectureRules.ROOT + ".billing..").check(MAIN_CLASSES);
    }

    @Test
    void jobGuardRuleDetectsUnguardedJobsAndListenersAndAllowsGuardedOnes() {
        assertThatThrownBy(() -> ArchitectureRules.billingJobsAndListenersDeclareRequiresModule(GUARD_FIXTURE_ROOT + "..").check(guardFixtures()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("UnguardedJobFixture")
                .hasMessageContaining("UnguardedListenerFixture")
                .hasMessageNotContaining("ClassGuardedJobFixture")
                .hasMessageNotContaining("MethodGuardedListenerFixture");
    }

    private static final String GUARD_FIXTURE_ROOT = ArchitectureRules.ROOT + ".architecture.fixture.guard";

    private static JavaClasses guardFixtures() {
        return ImportedApplicationClasses.fixturesIn(GUARD_FIXTURE_ROOT);
    }
}
