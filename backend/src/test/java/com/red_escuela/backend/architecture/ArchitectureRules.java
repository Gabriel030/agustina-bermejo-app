package com.red_escuela.backend.architecture;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.base.DescribedPredicate;

import com.tngtech.archunit.lang.CompositeArchRule;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.policy.Policy;
import com.red_escuela.backend.shared.domain.policy.PolicyRule;
import com.red_escuela.backend.shared.exception.BadRequestException;
import com.red_escuela.backend.shared.exception.ConflictException;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaFieldAccess;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import java.math.BigDecimal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.assignableTo;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.name;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.nameStartingWith;
import static com.tngtech.archunit.core.domain.properties.HasOwner.Predicates.With.owner;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noMethods;

public final class ArchitectureRules {

    public static final String ROOT = "com.red_escuela.backend";

    static final String MONEY_LIKE_NAME =
            "(?i).*(amount|price|fee|debt|balance|total|monto|cuota|matricula|percent|percentage|rate|grade|score|nota|promedio).*";

    static final String[] FEATURE_PACKAGES = {
            ROOT + ".academicrecord..", ROOT + ".academicstructure..", ROOT + ".analytics..", ROOT + ".announcement..",
            ROOT + ".attendance..", ROOT + ".billing..", ROOT + ".enrollment..", ROOT + ".evaluation..",
            ROOT + ".dataimport..", ROOT + ".graduation..", ROOT + ".identity..", ROOT + ".notification..", ROOT + ".reports..", ROOT + ".crm.."
    };

    static final String[] V2_BILLING_PACKAGES = {"..billing.configuration..", "..billing.operation..", "..billing.authorization..", "..billing.invoice..", "..billing.account..", "..billing.note..", "..billing.collections..", "..billing.payment..", "..billing.discount..", "..billing.annualupfront.."};

    static final String[] V2_BILLING_SUBDOMAINS = {ROOT + ".billing.configuration", ROOT + ".billing.operation", ROOT + ".billing.authorization", ROOT + ".billing.invoice", ROOT + ".billing.account", ROOT + ".billing.note", ROOT + ".billing.collections", ROOT + ".billing.payment", ROOT + ".billing.discount", ROOT + ".billing.annualupfront"};

    static final String LEGACY_COUPLED_ISSUING = ROOT.replace(".", "\\.") + "\\.billing\\.invoice\\.(?:InvoicePolicySetsConfiguration"
            + "|service\\.(?:EnrollmentBackedInvoiceIssuingContextLoader|InvoiceIssuingRequestFactory|ProgramAdmissionInvoiceIssuer|CourseAdmissionInvoiceIssuer|InvoiceView|InvoiceViewLoader|BankTransferReceiptResponseAssembler))(?:\\$.*)?";

    static final String PAYMENT_BRIDGE_UNTIL_PAYMENT_OPERATION = ROOT + ".billing.account.service.CurrentAccountAllocationService";

    static final String DEBIT_NOTE_ISSUER_CLASS = ROOT + ".billing.invoice.operation.DebitNoteIssuer";

    static final Set<String> PAYMENT_BRIDGE_ACCOUNT_METHODS = Set.of(
            "recordPaymentReceivedCredit", "recordCreditNoteIssuedCredit", "consumeUnallocatedCreditForAllocation", "restoreUnallocatedCreditFromReversedAllocation");

    static final Set<String> BILLING_LEGACY_FLAT_PACKAGES = Set.of("entity", "dto", "service", "usecase", "exception", "controller", "repository", "infrastructure");

    static final Set<String> ENROLLMENT_POST_LISTENERS = Set.of("ProgramEnrollmentAdmissionPaymentListener", "CourseEnrollmentAdmissionPaymentListener");

    static final Set<String> BILLING_SUBDOMAIN_FOLDERS = Set.of("domain", "policy", "operation", "usecase", "service", "repository", "controller", "dto", "exception");

    static final Map<String, Set<String>> BILLING_SUBDOMAIN_EXTRA_FOLDERS = Map.of("payment", Set.of("gateway"));

    private static final Pattern BILLING_SUBDOMAIN_REPOSITORY = Pattern.compile("com\\.red_escuela\\.backend\\.billing\\.([a-z]+)\\.repository(\\..*)?");

    private static final Set<String> PRIMITIVE_NUMBERS = Set.of(
            BigDecimal.class.getName(), Double.class.getName(), Float.class.getName(), "double", "float");

    private static final DescribedPredicate<JavaField> PRIMITIVE_NUMBER_TYPE =
            DescribedPredicate.describe("of a primitive number type",
                    field -> PRIMITIVE_NUMBERS.contains(field.getRawType().getName()));

    private ArchitectureRules() {
    }

    public static ArchRule noPrimitiveMoneyPercentOrGradeFields(String... packages) {
        return noFields()
                .that().areDeclaredInClassesThat().resideInAnyPackage(packages)
                .and().areDeclaredInClassesThat(DescribedPredicate.describe("not nested", (JavaClass c) -> !c.isNestedClass()))
                .and(PRIMITIVE_NUMBER_TYPE)
                .and().haveNameMatching(MONEY_LIKE_NAME)
                .should().haveNameMatching(".*")
                .because("money must be Money, percentages Percentage and grades Grade (com.red_escuela.backend.shared.domain), never BigDecimal/Double/Float");
    }

    public static ArchRule percentageDtoFieldsEndWithPercentOrRate(String... packages) {
        return fields()
                .that().areDeclaredInClassesThat().resideInAnyPackage(packages)
                .and().haveRawType(ROOT + ".shared.domain.Percentage")
                .should().haveNameMatching("(?i).*(percent|rate)")
                .because("a Percentage exposed in a DTO must be named with a Percent or Rate suffix");
    }

    public static ArchRule sharedDoesNotDependOnFeatures() {
        return noClasses()
                .that().resideInAPackage(ROOT + ".shared..")
                .should().dependOnClassesThat().resideInAnyPackage(FEATURE_PACKAGES)
                .because("shared is the common base and must not depend on any feature");
    }

    public static ArchRule useCaseServicesAreAnnotated() {
        return classes()
                .that().resideInAPackage("..usecase..")
                .and().haveSimpleNameEndingWith("Service")
                .and(DescribedPredicate.describe("top level", (JavaClass c) -> !c.isNestedClass()))
                .should().beAnnotatedWith(ROOT + ".shared.UseCase")
                .because("a *Service in a usecase package is a use case and must carry @UseCase");
    }

    public static ArchRule plainServicesAreNotUseCases() {
        return noClasses()
                .that().resideInAnyPackage("..service..", "..specialist..")
                .should().beAnnotatedWith(ROOT + ".shared.UseCase")
                .because("@UseCase is reserved for classes in a usecase package");
    }

    public static ArchRule invoicesAreCancelledOnlyThroughTheCancellationOperation() {
        return noClasses()
                .that().resideOutsideOfPackages("..billing.note.service..", "..billing.invoice.domain..", "..billing.note.domain..")
                .should().callCodeUnitWhere(DescribedPredicate.describe("an application of a credit note to an invoice or of a cancellation",
                        (com.tngtech.archunit.core.domain.JavaCall<?> call) ->
                                call.getTargetOwner().getName().equals(ROOT + ".billing.invoice.domain.Invoice") && call.getTarget().getName().equals("applyCreditNote")))
                .allowEmptyShould(true)
                .because("a credit note reaches an invoice only through the note operations");
    }

    public static ArchRule cancellationApplicationsAreBuiltOnlyByTheCancellationOperation() {
        return noClasses()
                .that().doNotHaveFullyQualifiedName(ROOT + ".billing.note.service.CancelInvoiceOperation")
                .and().doNotHaveFullyQualifiedName(ROOT + ".billing.note.service.LateFeeCorrectionCreditNoteIssuer")
                .should().callCodeUnitWhere(DescribedPredicate.describe("the creation of a cancellation application",
                        (com.tngtech.archunit.core.domain.JavaCall<?> call) -> call.getTargetOwner().getName().equals(ROOT + ".billing.note.domain.CreditNote")
                                && call.getTarget().getName().equals("toInvoiceCancellationApplication")))
                .allowEmptyShould(true)
                .because("a cancellation reaches an invoice only through the CANCEL_INVOICE operation or the late fee correction issuer, which keeps the charge key");
    }

    public static ArchRule approvedSubjectsAreReadOnlyThroughTheApprovalLookup() {
        return noClasses()
                .that().doNotHaveFullyQualifiedName(ROOT + ".enrollment.api.SubjectApprovalLookup")
                .should().callMethodWhere(target(owner(assignableTo(ROOT + ".enrollment.repository.SubjectSectionEnrollmentRepository")))
                        .and(target(name("findCurriculumProgressRows")).or(target(name("findPrerequisiteStatusRows")))))
                .allowEmptyShould(true)
                .because("a subject counts as approved by coursework or by equivalence, and only SubjectApprovalLookup unifies both");
    }

    public static ArchRule lateFeeCorrectionCreditNotesAreIssuedOnlyByTheirOperation() {
        return noClasses()
                .that().doNotHaveFullyQualifiedName(ROOT + ".billing.collections.operation.LateFeeCorrectionCreditNoteOperation")
                .and().doNotHaveFullyQualifiedName(ROOT + ".billing.note.service.LateFeeCorrectionCreditNoteIssuer")
                .and().doNotHaveFullyQualifiedName(ROOT + ".billing.note.service.LateFeeAnnulmentOnInstallmentCancellation")
                .should().callMethodWhere(target(owner(assignableTo(ROOT + ".billing.note.service.LateFeeCorrectionCreditNoteIssuer")))
                        .and(target(name("issueCorrectionCreditNote"))))
                .allowEmptyShould(true)
                .because("a late fee correction credit note must go through its operation, or through the annulment that rides on the cancellation of its installment, which validate the target debit note");
    }

    public static ArchRule lateFeeAnnulmentOnCancellationIsCalledOnlyByTheCancellationOperation() {
        return noClasses()
                .that().doNotHaveFullyQualifiedName(ROOT + ".billing.note.service.CancelInvoiceOperation")
                .and().doNotHaveFullyQualifiedName(ROOT + ".billing.note.service.LateFeeAnnulmentOnInstallmentCancellation")
                .should().callMethodWhere(target(owner(assignableTo(ROOT + ".billing.note.service.LateFeeAnnulmentOnInstallmentCancellation")))
                        .and(target(name("annulLiveLateFeesOfInstallment"))))
                .allowEmptyShould(true)
                .because("the late fees of an installment are annulled only inside the cancellation of that installment, under its account and installment locks");
    }

    public static ArchRule invoicesAreIssuedOnlyByInvoiceIssuingService() {
        return noClasses().that().resideOutsideOfPackages("..billing.invoice.operation..", "..billing.invoice.domain..")
                .should().callMethodWhere(target(name("issueInvoice")).and(target(owner(assignableTo(Invoice.class)))))
                .because("every invoice must be issued through the ISSUE_INVOICE operation");
    }

    public static ArchRule invoicePaymentAllocationIsCalledOnlyByTheInvoiceAndPaymentPackages() {
        return noClasses().that().resideOutsideOfPackages("..billing.invoice..", "..billing.usecase.payment..")
                .and().doNotHaveFullyQualifiedName(ROOT + ".billing.account.service.CurrentAccountAllocationService")
                .should().callMethodWhere(target(name("allocateFullInvoicePayment")).and(target(owner(assignableTo(Invoice.class)))))
                .because("a payment allocation must be registered together with its credit in the current account");
    }

    public static ArchRule enrollmentLifecycleNeverWritesBillingMoney() {
        return noClasses().that().resideInAnyPackage("..enrollment..", "..graduation..")
                .should().dependOnClassesThat().resideInAnyPackage("..billing.note..", "..billing.account..")
                .orShould().callMethodWhere(target(owner(assignableTo(Invoice.class)))
                        .and(target(name("applyCreditNote")).or(target(name("allocateFullInvoicePayment"))).or(target(name("reversePaymentAllocation")))
                                .or(target(name("markInvoiceAsOverdue"))).or(target(name("issueInvoice")))))
                .because("a withdrawal or a graduation never touches invoices, credit notes or the current account; billing decides through its port (D-142, D-296)");
    }

    public static ArchRule enrollmentReadsStudentDebtOnlyThroughTheDebtGuard() {
        return noClasses().that().resideInAPackage("..enrollment..")
                .should().callMethodWhere(target(owner(assignableTo(InvoiceRepository.class)))
                        .and(target(name("existsByStudentIdAndPaymentStatus"))
                                .or(target(name("existsOpenInvoiceOfWithdrawnEnrollmentByStudentId")))
                                .or(target(name("existsOpenInvoiceOfWithdrawnEnrollmentInPendingRequestByStudentId")))))
                .because("the debt that blocks a new enrollment is decided only by EnrollmentDebtGuard and its policy (D-142, D-314)");
    }

    public static ArchRule attendanceCountsAreReadOnlyByTheAttendanceStandingReader() {
        return noClasses()
                .that().doNotHaveFullyQualifiedName(ROOT + ".attendance.api.AttendanceStandingReader")
                .and().doNotHaveFullyQualifiedName(ROOT + ".attendance.entity.AttendanceStatus")
                .should().callMethodWhere(target(owner(assignableTo(ROOT + ".attendance.entity.AttendanceStatus")))
                        .and(target(name("absenceStatuses")).or(target(name("countsAsAbsence")))))
                .orShould().callMethodWhere(target(owner(assignableTo(ROOT + ".attendance.repository.AttendanceRepository")))
                        .and(target(nameStartingWith("count"))))
                .because("the absences that count, the pending ones, the allowed ones and the percentage are decided only by AttendanceStandingReader, so the free decision, the roster, the notices and the export never diverge");
    }

    public static ArchRule policiesArePure() {
        return noClasses().that().resideInAnyPackage("..policy..", "..billing.planning..", "..statemachine..")
                .should().dependOnClassesThat().resideInAnyPackage("org.springframework..", "jakarta.persistence..", "..repository..")
                .because("policies and planners are pure domain logic");
    }

    public static ArchRule monthlyInvoicePlannersDependOnlyOnPlanningPoliciesAndDomain() {
        return classes().that().haveSimpleNameEndingWith("MonthlyInvoicePlanner").and().areNotInterfaces()
                .should().onlyDependOnClassesThat().resideInAnyPackage("..billing.planning..", "..billing.invoice.domain..", "..billing.entity..",
                        "..shared.domain..", "java..")
                .allowEmptyShould(true)
                .because("planners only orchestrate policies over planning facts");
    }

    public static ArchRule businessExceptionsAreThrownOnlyByPolicyEvaluation(String... v2Packages) {
        return noClasses()
                .that().resideInAnyPackage(v2Packages)
                .and().haveNameNotMatching(LEGACY_COUPLED_ISSUING)
                .and().resideOutsideOfPackages("..policy..", "..domain..", ROOT + ".shared.domain.policy..")
                .and().areNotAssignableTo(BadRequestException.class)
                .and().areNotAssignableTo(ConflictException.class)
                .should().callConstructorWhere(target(owner(assignableTo(BadRequestException.class)))
                        .or(target(owner(assignableTo(ConflictException.class)))))
                .allowEmptyShould(true)
                .because("business rejections come out of policy evaluation, never from an if in a use case or service");
    }

    public static ArchRule useCasesDependOnlyOnPortsRepositoriesAndPolicies(String subdomain) {
        List<String> allowedPackages = new ArrayList<>(List.of(
                subdomain + ".repository..", subdomain + ".policy..", subdomain + ".domain..", subdomain + ".service..",
                subdomain + ".dto..", subdomain + ".usecase..", subdomain + ".events..", ROOT + ".shared..", ROOT + ".billing.operation..",
                "java..", "org.springframework..", "jakarta.transaction..", "org.slf4j.."));
        if (subdomain.endsWith(".billing")) {
            allowedPackages.add(subdomain + ".*.service..");
        }
        String because = "a use case orchestrates ports, repositories and policies of its own subdomain";
        String storedDescription = classes()
                .that().resideInAPackage(subdomain + ".usecase..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(allowedPackages.toArray(String[]::new))
                .because(because).getDescription();
        allowedPackages.add(subdomain + ".specialist..");
        if (subdomain.endsWith(".billing")) {
            allowedPackages.add(subdomain + ".*.specialist..");
        }
        return classes()
                .that().resideInAPackage(subdomain + ".usecase..")
                .should().onlyDependOnClassesThat().resideInAnyPackage(allowedPackages.toArray(String[]::new))
                .allowEmptyShould(true)
                .because(because)
                .as(storedDescription);
    }

    public static ArchRule subdomainsDoNotUseOtherSubdomainRepositories(String subdomain) {
        String name = subdomain.substring(subdomain.lastIndexOf('.') + 1);
        return classes()
                .that().resideInAPackage(subdomain + "..")
                .should(notDependOnRepositoryOfAnotherSubdomain(name))
                .allowEmptyShould(true)
                .because("a billing subdomain reaches another one through its service or port, never through its repository");
    }

    private static ArchCondition<JavaClass> notDependOnRepositoryOfAnotherSubdomain(String ownSubdomain) {
        return new ArchCondition<>("not depend on the repository of another billing subdomain") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
                    Matcher target = BILLING_SUBDOMAIN_REPOSITORY.matcher(dependency.getTargetClass().getPackageName());
                    if (target.matches() && !target.group(1).equals(ownSubdomain)) {
                        events.add(SimpleConditionEvent.violated(dependency, dependency.getDescription()));
                    }
                }
            }
        };
    }

    public static ArchRule regularCourseworkMethodsAreNotCalledIsRegular() {
        return noMethods()
                .should().haveName("isRegular")
                .orShould().haveName("hasActiveEnrollment")
                .allowEmptyShould(true)
                .because("a course enrollment answers hasRegularCoursework() and the program progress answers hasActiveCoursework(); a bare isRegular() hides which of the four meanings of regular it is");
    }

    public static ArchRule institutionalRegularityRulesKeepTheirInstitutionalName() {
        return noClasses()
                .should().haveSimpleName("RegularityRule")
                .orShould().haveSimpleName("ProgramRegularityRule")
                .orShould().haveSimpleName("CourseRegularityRule")
                .allowEmptyShould(true)
                .because("the rules that decide the institutional regular student are InstitutionalRegularityRule and its derivatives");
    }

    public static ArchRule billingV2EntitiesHaveNoPublicSetters(Class<? extends java.lang.annotation.Annotation> entityAnnotation, String... v2Packages) {
        return noMethods()
                .that().areDeclaredInClassesThat().resideInAnyPackage(v2Packages)
                .and().areDeclaredInClassesThat().areAnnotatedWith(entityAnnotation)
                .and().arePublic()
                .and().haveNameMatching("set[A-Z].*")
                .should().haveNameMatching(".*")
                .allowEmptyShould(true)
                .because("entities change state through intention-revealing methods, not setters");
    }

    public static ArchRule everyPolicyDeclaresItsRule() {
        return classes()
                .that().implement(Policy.class)
                .and().areNotInterfaces()
                .and().areNotAnonymousClasses()
                .should(declareViolationCodesAndDecisions())
                .allowEmptyShould(true)
                .because("the live catalog needs each policy's violation codes and decisions");
    }

    private static ArchCondition<JavaClass> declareViolationCodesAndDecisions() {
        return new ArchCondition<>("be annotated with @PolicyRule with at least one violation code and one decision") {
            @Override
            public void check(JavaClass policy, ConditionEvents events) {
                if (!policy.isAnnotatedWith(PolicyRule.class)) {
                    events.add(SimpleConditionEvent.violated(policy, policy.getName() + " is not annotated with @PolicyRule"));
                    return;
                }
                JavaAnnotation<JavaClass> rule = policy.getAnnotationOfType(PolicyRule.class.getName());
                if (isEmpty(rule, "violationCodes") || isEmpty(rule, "decisions")) {
                    events.add(SimpleConditionEvent.violated(policy, policy.getName() + " has an empty @PolicyRule"));
                }
            }

            private boolean isEmpty(JavaAnnotation<JavaClass> rule, String property) {
                return rule.get(property).map(value -> ((Object[]) value).length == 0).orElse(true);
            }
        };
    }

    public static ArchRule asyncProcessingIsNotUsedInEnrollmentAndOnlyInBillingPostListeners(String enrollmentPackage, String billingPackage) {
        ArchCondition<com.tngtech.archunit.core.domain.JavaMethod> allowedOwner = new ArchCondition<>("be declared outside enrollment and, in billing, only in a post listener") {
            @Override
            public void check(com.tngtech.archunit.core.domain.JavaMethod method, ConditionEvents events) {
                JavaClass owner = method.getOwner();
                boolean inEnrollment = owner.getPackageName().startsWith(enrollmentPackage);
                boolean inBilling = owner.getPackageName().startsWith(billingPackage);
                boolean enrollmentPostListener = inEnrollment && ENROLLMENT_POST_LISTENERS.contains(owner.getSimpleName());
                boolean allowed = enrollmentPostListener || (!inEnrollment && !(inBilling && !owner.getSimpleName().endsWith("Listener")));
                events.add(new SimpleConditionEvent(method, allowed, method.getFullName() + " is async processing in a forbidden place"));
            }
        };
        return com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods().that().areAnnotatedWith(org.springframework.modulith.events.ApplicationModuleListener.class)
                .or().areAnnotatedWith(org.springframework.scheduling.annotation.Async.class).should(allowedOwner)
                .because("payment and allocation are processed synchronously; async only for idempotent post-commit listeners, including the enrollment derived from the admission payment (D-231, D-178, D-183)");
    }

    public static ArchRule domainEventsCarryNoEntities(Class<? extends java.lang.annotation.Annotation> entityAnnotation) {
        return noFields()
                .that().areDeclaredInClassesThat().areAssignableTo(com.red_escuela.backend.shared.event.DomainEvent.class)
                .should().haveRawType(DescribedPredicate.describe("a JPA entity", (JavaClass type) -> type.isAnnotatedWith(entityAnnotation)))
                .allowEmptyShould(true)
                .because("domain events are serialized into event_publication and carry ids and plain values, never entities");
    }

    public static ArchRule billingControllersDeclareRequiresModule(String billingPackage) {
        ArchCondition<JavaClass> condition = new ArchCondition<>("declare @RequiresModule on the class or on every request mapping") {
            @Override
            public void check(JavaClass controller, ConditionEvents events) {
                boolean classGuarded = controller.isAnnotatedWith(com.red_escuela.backend.shared.module.RequiresModule.class);
                java.util.List<String> unguarded = controller.getMethods().stream()
                        .filter(method -> REQUEST_MAPPINGS.stream().anyMatch(method::isAnnotatedWith))
                        .filter(method -> !method.isAnnotatedWith(com.red_escuela.backend.shared.module.RequiresModule.class))
                        .map(method -> method.getName())
                        .sorted()
                        .toList();
                boolean satisfied = classGuarded || unguarded.isEmpty();
                events.add(new SimpleConditionEvent(controller, satisfied,
                        controller.getName() + " exposes endpoints without @RequiresModule: " + unguarded));
            }
        };
        return classes()
                .that().resideInAPackage(billingPackage)
                .and(DescribedPredicate.describe("are controllers", (JavaClass javaClass) ->
                        javaClass.isAnnotatedWith(org.springframework.web.bind.annotation.RestController.class)
                                || javaClass.getPackageName().contains(".controller")))
                .should(condition)
                .allowEmptyShould(true)
                .because("with billing off every billing endpoint answers 404 (R-G1, Epic 19)");
    }

    public static ArchRule billingJobsAndListenersDeclareRequiresModule(String billingPackage) {
        ArchCondition<com.tngtech.archunit.core.domain.JavaMethod> condition = new ArchCondition<>("be guarded by @RequiresModule on the method or its class") {
            @Override
            public void check(com.tngtech.archunit.core.domain.JavaMethod method, ConditionEvents events) {
                boolean guarded = method.isAnnotatedWith(com.red_escuela.backend.shared.module.RequiresModule.class)
                        || method.getOwner().isAnnotatedWith(com.red_escuela.backend.shared.module.RequiresModule.class);
                events.add(new SimpleConditionEvent(method, guarded, method.getFullName() + " is a job or listener without @RequiresModule"));
            }
        };
        return com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods()
                .that().areDeclaredInClassesThat().resideInAPackage(billingPackage)
                .and(DescribedPredicate.describe("are scheduled jobs or event listeners", (com.tngtech.archunit.core.domain.JavaMethod method) ->
                        JOB_AND_LISTENER_ANNOTATIONS.stream().anyMatch(method::isAnnotatedWith)))
                .should(condition)
                .allowEmptyShould(true)
                .because("with billing off no billing job or listener runs (R-G2, Epic 19)");
    }

    private static final java.util.List<Class<? extends java.lang.annotation.Annotation>> REQUEST_MAPPINGS = java.util.List.of(
            org.springframework.web.bind.annotation.RequestMapping.class,
            org.springframework.web.bind.annotation.GetMapping.class,
            org.springframework.web.bind.annotation.PostMapping.class,
            org.springframework.web.bind.annotation.PutMapping.class,
            org.springframework.web.bind.annotation.PatchMapping.class,
            org.springframework.web.bind.annotation.DeleteMapping.class);

    private static final java.util.List<Class<? extends java.lang.annotation.Annotation>> JOB_AND_LISTENER_ANNOTATIONS = java.util.List.of(
            org.springframework.scheduling.annotation.Scheduled.class,
            org.springframework.modulith.events.ApplicationModuleListener.class,
            org.springframework.context.event.EventListener.class,
            org.springframework.transaction.event.TransactionalEventListener.class);

    public static ArchRule academicStructureDoesNotDependOnBilling() {
        return noClasses()
                .that().resideInAPackage(ROOT + ".academicstructure..")
                .should().dependOnClassesThat().resideInAPackage("..billing..")
                .because("billing plugs into academic structure through ports declared there");
    }

    public static ArchRule persistedBillingAmountsAreNonNegative(Class<? extends java.lang.annotation.Annotation> entityAnnotation, String... v2Packages) {
        return noFields()
                .that().areDeclaredInClassesThat().resideInAnyPackage(v2Packages)
                .and().areDeclaredInClassesThat().areAnnotatedWith(entityAnnotation)
                .and().haveRawType(Money.class)
                .should().haveNameMatching(".*")
                .allowEmptyShould(true)
                .because("persisted billing amounts are NonNegativeMoney (D-171)");
    }
    public static ArchRule invoicesAreCreatedOnlyByInvoiceFactory(String invoiceClassName, String factoryClassName) {
        return noClasses()
                .that().doNotHaveFullyQualifiedName(factoryClassName)
                .and().doNotHaveFullyQualifiedName(invoiceClassName)
                .should().callCodeUnitWhere(DescribedPredicate.describe("a creator of " + invoiceClassName,
                        (com.tngtech.archunit.core.domain.JavaCall<?> call) -> call.getTargetOwner().getName().equals(invoiceClassName)
                                && (call.getTarget().getName().equals("createDraftInvoice") || call.getTarget().getName().equals("<init>"))))
                .because("every V2 invoice draft is created by InvoiceFactory");
    }

    public static ArchRule statusFieldIsWrittenOnlyThroughItsTransitionTable(String aggregateClassName, String fieldName,
                                                                           String transitionMethodName, String machineClassName) {
        return classes()
                .should(writeTheFieldOnlyInTheTransitionMethodThatCallsTheMachine(aggregateClassName, fieldName, transitionMethodName, machineClassName))
                .because("the status " + fieldName + " changes only through its state transition table");
    }

    private static ArchCondition<JavaClass> writeTheFieldOnlyInTheTransitionMethodThatCallsTheMachine(
            String aggregateClassName, String fieldName, String transitionMethodName, String machineClassName) {
        return new ArchCondition<>("write " + fieldName + " only inside " + transitionMethodName + ", which must call " + machineClassName) {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                for (JavaFieldAccess access : origin.getFieldAccessesFromSelf()) {
                    boolean isWrite = access.getAccessType() == JavaFieldAccess.AccessType.SET;
                    boolean isTheField = access.getTargetOwner().getName().equals(aggregateClassName) && access.getTarget().getName().equals(fieldName);
                    boolean insideTransitionMethod = access.getOrigin().getName().equals(transitionMethodName);
                    if (isWrite && isTheField && !insideTransitionMethod) {
                        events.add(SimpleConditionEvent.violated(access, access.getDescription()));
                    }
                }
                if (origin.getName().equals(aggregateClassName)) {
                    boolean callsTheMachine = origin.getMethods().stream()
                            .filter(method -> method.getName().equals(transitionMethodName))
                            .flatMap(method -> method.getMethodCallsFromSelf().stream())
                            .anyMatch(call -> call.getTargetOwner().getName().equals(machineClassName));
                    if (!callsTheMachine) {
                        events.add(SimpleConditionEvent.violated(origin, origin.getName() + "." + transitionMethodName + " does not call " + machineClassName));
                    }
                }
            }
        };
    }

    public static ArchRule billingV2DoesNotDependOnLegacyBilling(String... v2Packages) {
        return noClasses()
                .that().resideInAnyPackage(v2Packages)
                .and().haveNameNotMatching(LEGACY_COUPLED_ISSUING)
                .should().dependOnClassesThat().resideInAnyPackage(
                        ROOT + ".billing.entity..", ROOT + ".billing.repository..", ROOT + ".billing.service..",
                        ROOT + ".billing.usecase..")
                .allowEmptyShould(true)
                .because("the V2 billing model must not depend on the legacy billing code that V2-02 replaces");
    }

    public static ArchRule paymentAllocationsAreAppendOnly(String allocationClassName, String allocationRepositoryClassName) {
        return classes()
                .should(new ArchCondition<JavaClass>("be append-only") {
                    @Override
                    public void check(JavaClass origin, ConditionEvents events) {
                        if (origin.getName().equals(allocationClassName)) {
                            origin.getMethods().stream()
                                    .filter(method -> method.getModifiers().contains(com.tngtech.archunit.core.domain.JavaModifier.PUBLIC))
                                    .filter(method -> method.getName().startsWith("set"))
                                    .forEach(method -> events.add(SimpleConditionEvent.violated(method, method.getFullName() + " is a public setter of an append-only allocation")));
                        }
                        if (origin.getName().equals(allocationRepositoryClassName)) {
                            origin.getMethods().stream()
                                    .filter(method -> method.getName().startsWith("delete") || method.getName().startsWith("remove")
                                            || method.isAnnotatedWith(org.springframework.data.jpa.repository.Modifying.class))
                                    .forEach(method -> events.add(SimpleConditionEvent.violated(method, method.getFullName() + " modifies allocations")));
                        }
                    }
                })
                .because("payment allocations are never updated nor deleted: a reversal is a new row (D-094)");
    }

    public static ArchRule currentAccountEntriesAreAppendOnly(String entryClassName, String entryRepositoryClassName,
                                                              String accountRepositoryClassName, String allowedModifyingMethod) {
        return classes()
                .should(new ArchCondition<JavaClass>("be append-only") {
                    @Override
                    public void check(JavaClass origin, ConditionEvents events) {
                        if (origin.getName().equals(entryClassName)) {
                            origin.getMethods().stream()
                                    .filter(method -> method.getModifiers().contains(com.tngtech.archunit.core.domain.JavaModifier.PUBLIC))
                                    .filter(method -> !method.getName().startsWith("get"))
                                    .forEach(method -> events.add(SimpleConditionEvent.violated(method, method.getFullName() + " is a public non-getter of an append-only entry")));
                        }
                        if (origin.getName().equals(entryRepositoryClassName)) {
                            origin.getMethods().stream()
                                    .filter(method -> method.getName().startsWith("delete") || method.getName().startsWith("remove")
                                            || method.isAnnotatedWith(org.springframework.data.jpa.repository.Modifying.class))
                                    .forEach(method -> events.add(SimpleConditionEvent.violated(method, method.getFullName() + " modifies entries")));
                        }
                        if (origin.getName().equals(accountRepositoryClassName)) {
                            origin.getMethods().stream()
                                    .filter(method -> method.isAnnotatedWith(org.springframework.data.jpa.repository.Modifying.class))
                                    .filter(method -> !method.getName().equals(allowedModifyingMethod))
                                    .forEach(method -> events.add(SimpleConditionEvent.violated(method, method.getFullName() + " is an unexpected modifying query")));
                        }
                    }
                })
                .because("current account entries are never updated nor deleted (D-144)");
    }

    public static ArchRule methodIsCalledOnlyBy(String ownerClassName, java.util.function.Predicate<String> methodNameFilter,
                                                String allowedCallerClassName, Class<?> allowedCallerType, String description) {
        return methodIsCalledOnlyBy(ownerClassName, methodNameFilter, allowedCallerClassName, allowedCallerType, description, "", Set.of());
    }

    public static ArchRule methodIsCalledOnlyBy(String ownerClassName, java.util.function.Predicate<String> methodNameFilter,
                                                String allowedCallerClassName, Class<?> allowedCallerType, String description,
                                                String bridgeCallerClassName, Set<String> bridgeMethodNames) {
        return noClasses()
                .that().doNotHaveFullyQualifiedName(ownerClassName)
                .and().doNotHaveFullyQualifiedName(allowedCallerClassName)
                .and(DescribedPredicate.not(assignableTo(allowedCallerType)))
                .should().callCodeUnitWhere(DescribedPredicate.describe("a " + description + " on " + ownerClassName,
                        (com.tngtech.archunit.core.domain.JavaCall<?> call) -> call.getTargetOwner().getName().equals(ownerClassName)
                                && methodNameFilter.test(call.getTarget().getName())
                                && !(isTheBridge(call.getOriginOwner().getName(), bridgeCallerClassName)
                                && bridgeMethodNames.contains(call.getTarget().getName()))))
                .allowEmptyShould(true)
                .because(description + " is allowed only to " + allowedCallerType.getSimpleName() + " implementations");
    }

    private static boolean isTheBridge(String callerClassName, String bridgeCallerClassName) {
        if (bridgeCallerClassName.isEmpty()) {
            return false;
        }
        for (String bridge : bridgeCallerClassName.split(",")) {
            if (callerClassName.equals(bridge) || callerClassName.startsWith(bridge + "$")) {
                return true;
            }
        }
        return false;
    }

    public static ArchRule economicStateIsPersistedOnlyByOperations(String invoiceRepositoryClassName, Class<?> operationType) {
        return methodIsCalledOnlyBy(invoiceRepositoryClassName, name -> name.equals("save"), invoiceRepositoryClassName, operationType,
                "save of the invoice", DEBIT_NOTE_ISSUER_CLASS, Set.of("save"));
    }

    public static ArchRule debitNotesAreIssuedOnlyThroughOperations(Class<?> operationType) {
        return methodIsCalledOnlyBy(DEBIT_NOTE_ISSUER_CLASS, name -> name.startsWith("issue"), DEBIT_NOTE_ISSUER_CLASS, operationType,
                "issuing of a debit note");
    }

    public static ArchRule gatewaySpecificCodeStaysInItsAdapter(String sdkPackage, String adapterPackage, Set<String> frozenLegacyClasses) {
        return noClasses()
                .that().resideOutsideOfPackage(adapterPackage)
                .and(DescribedPredicate.describe("are not frozen legacy classes", (JavaClass javaClass) -> !frozenLegacyClasses.contains(javaClass.getName())))
                .should().dependOnClassesThat().resideInAPackage(sdkPackage)
                .allowEmptyShould(true)
                .because("a payment provider's SDK is used only inside its own adapter (D-082)");
    }

    public static ArchRule currentAccountIsWrittenOnlyThroughItsService(String serviceClassName, String... repositoryClassNames) {
        return noClasses()
                .that().doNotHaveFullyQualifiedName(serviceClassName)
                .should().callCodeUnitWhere(DescribedPredicate.describe("a save of the current account repositories",
                        (com.tngtech.archunit.core.domain.JavaCall<?> call) -> java.util.Arrays.asList(repositoryClassNames).contains(call.getTargetOwner().getName())
                                && call.getTarget().getName().equals("save")))
                .allowEmptyShould(true)
                .because("the current account is written only through StudentCurrentAccountService");
    }

    public static ArchRule currentAccountServiceIsCalledOnlyByOperations(String serviceClassName, Class<?> operationType) {
        return methodIsCalledOnlyBy(serviceClassName, name -> name.startsWith("record") || name.startsWith("allocate") || name.startsWith("consume") || name.startsWith("restore"), serviceClassName, operationType,
                "recording of an account entry or allocation of its credit", PAYMENT_BRIDGE_UNTIL_PAYMENT_OPERATION, PAYMENT_BRIDGE_ACCOUNT_METHODS);
    }

    public static ArchRule billingClassesLiveInTheirSubdomainFolders(String billingRoot, Set<String> frozenLegacyClasses) {
        return classes()
                .that().resideInAPackage(billingRoot + "..")
                .should(new ArchCondition<JavaClass>("live in billing/<subdomain>/{" + String.join(",", new java.util.TreeSet<>(BILLING_SUBDOMAIN_FOLDERS)) + "} or be a frozen legacy class") {
                    @Override
                    public void check(JavaClass javaClass, ConditionEvents events) {
                        JavaClass top = javaClass;
                        while (top.getEnclosingClass().isPresent()) {
                            top = top.getEnclosingClass().get();
                        }
                        String pkg = top.getPackageName();
                        String relative = pkg.length() > billingRoot.length() ? pkg.substring(billingRoot.length() + 1) : "";
                        String[] segments = relative.isEmpty() ? new String[0] : relative.split("\\.");
                        boolean allowed;
                        if (segments.length == 0 || top.getSimpleName().equals("package-info")) {
                            allowed = true;
                        } else if (BILLING_LEGACY_FLAT_PACKAGES.contains(segments[0])) {
                            allowed = frozenLegacyClasses.contains(top.getName());
                        } else if (segments.length == 1) {
                            allowed = true;
                        } else {
                            allowed = BILLING_SUBDOMAIN_FOLDERS.contains(segments[1]) || BILLING_SUBDOMAIN_EXTRA_FOLDERS.getOrDefault(segments[0], Set.of()).contains(segments[1]);
                        }
                        if (!allowed) {
                            events.add(SimpleConditionEvent.violated(javaClass, javaClass.getName() + " is outside the subdomain folders and not a frozen legacy class"));
                        }
                    }
                })
                .because("billing packages put the subdomain first and legacy flat packages cannot grow (D-173)");
    }
}
