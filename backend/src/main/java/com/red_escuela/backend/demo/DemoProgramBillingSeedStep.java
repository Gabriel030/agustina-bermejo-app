package com.red_escuela.backend.demo;

import com.red_escuela.backend.identity.api.DemoStudentIdentityCompleter;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import com.red_escuela.backend.demo.infrastructure.DemoHttpClient.Outcome;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("demo")
public class DemoProgramBillingSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 70;

    private static final Map<String, String> HOLIDAYS_PER_YEAR = Map.of("01-01", "Año Nuevo", "03-24", "Día de la Memoria", "04-02", "Día de Malvinas",
            "05-01", "Día del Trabajador", "05-25", "Revolución de Mayo", "07-09", "Día de la Independencia", "12-25", "Navidad");

    private static final YearMonth LAST_MONTH = YearMonth.of(2026, 12);
    private static final LocalDate FINAL_DAY = LocalDate.of(2026, 12, 10);
    private static final java.util.Set<DemoBillingCatalog.Scenario> PAYS_LAST_MONTH = java.util.EnumSet.of(DemoBillingCatalog.Scenario.ON_TIME,
            DemoBillingCatalog.Scenario.SCHOLARSHIP, DemoBillingCatalog.Scenario.ENTRY_DISCOUNT);

    private static final Logger log = LoggerFactory.getLogger(DemoProgramBillingSeedStep.class);

    private final DemoSeedSession session;
    private final DemoClock clock;
    private final JdbcTemplate jdbcTemplate;
    private final CurrentBillingModePort billingMode;
    private final DemoStudentIdentityCompleter identityCompleter;
    private final Map<String, Long> programIds = new LinkedHashMap<>();
    private final Map<String, Long> cohortIds = new LinkedHashMap<>();
    private final Map<Integer, Long> termIds = new LinkedHashMap<>();
    private final Map<String, Long> templateIds = new LinkedHashMap<>();
    private final Map<String, Long> planOptionIds = new LinkedHashMap<>();
    private final Map<String, Long> enrollmentIds = new LinkedHashMap<>();
    private final Map<String, List<Long>> sectionIds = new LinkedHashMap<>();
    private final Map<String, Long> pendingReceiptIds = new LinkedHashMap<>();
    private final List<String> activeStudents = new ArrayList<>();
    private final List<DemoBillingTimelineParticipant> participants;
    private DemoBillingLedger ledger;

    public DemoProgramBillingSeedStep(DemoSeedSession session, DemoClock clock, JdbcTemplate jdbcTemplate, CurrentBillingModePort billingMode,
                                      DemoStudentIdentityCompleter identityCompleter,
                                      List<DemoBillingTimelineParticipant> participants) {
        this.participants = participants;
        this.session = session;
        this.clock = clock;
        this.jdbcTemplate = jdbcTemplate;
        this.billingMode = billingMode;
        this.identityCompleter = identityCompleter;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "facturación de carreras";
    }

    @Override
    public void seed(DemoDataset dataset) {
        if (!DemoDataset.FULL.equals(dataset.name()) || billingMode.currentMode() != BillingMode.FULL) {
            log.info("Seed demo: la facturación de carreras solo se siembra con dataset full y facturación completa");
            return;
        }
        if (programExists(DemoBillingCatalog.LOGISTICS)) {
            return;
        }
        try {
            programIds.clear();
            cohortIds.clear();
            termIds.clear();
            templateIds.clear();
            enrollmentIds.clear();
            planOptionIds.clear();
            sectionIds.clear();
            pendingReceiptIds.clear();
            activeStudents.clear();
            ledger = new DemoBillingLedger(session);
            travelTo(LocalDate.of(2025, 1, 15));
            configureLateFees();
            createStructure(2025);
            registerStudents();
            runTimeline();
        } finally {
            clock.backToPresent();
        }
    }

    private boolean programExists(String name) {
        return session.findIdByName(session.api().get(DemoPersona.ADMIN, "/programs"), name) != null;
    }

    private void travelTo(LocalDate date) {
        clock.travelTo(date);
    }

    private LocalDateTime now() {
        return LocalDateTime.ofInstant(clock.instant(), ZoneId.of("America/Argentina/Buenos_Aires"));
    }

    private void createStructure(int year) {
        long termId = findOrCreateAnnualTerm(year);
        termIds.put(year, termId);
        if (year == DemoBillingCatalog.FIRST_BILLED_YEAR) {
            for (DemoBillingCatalog.ProgramSpec spec : DemoBillingCatalog.PROGRAMS) {
                createProgram(spec);
            }
        }
        for (DemoBillingCatalog.ProgramSpec spec : DemoBillingCatalog.PROGRAMS) {
            long templateId = session.api().post(DemoPersona.DIRECTOR, "/programs/" + programIds.get(spec.name()) + "/year-billing-templates",
                    Map.of("termId", termId, "recurringFeeInvoicesCount", DemoBillingCatalog.INSTALLMENTS_PER_YEAR)).get("id").asLong();
            templateIds.put(spec.name() + "|" + year, templateId);
        }
        for (DemoBillingCatalog.CohortSpec cohort : DemoBillingCatalog.COHORTS) {
            if (cohort.year() == year) {
                createCohort(cohort);
            }
        }
    }

    private void createProgram(DemoBillingCatalog.ProgramSpec spec) {
        Map<String, Object> program = new LinkedHashMap<>();
        program.put("name", spec.name());
        program.put("totalYears", 2);
        program.put("totalCreditsRequired", spec.firstYearSubjects().size() * 5);
        program.put("price", Map.of("amount", spec.monthlyPrice().toPlainString(), "currency", "ARS"));
        program.put("enrollmentFeeAmount", Map.of("amount", spec.enrollmentFee().toPlainString(), "currency", "ARS"));
        long programId = session.api().post(DemoPersona.ADMIN, "/programs", program).get("id").asLong();
        programIds.put(spec.name(), programId);
        planOptionIds.put(spec.name(), session.api().post(DemoPersona.DIRECTOR, "/programs/" + programId + "/payment-plan-options",
                Map.of("description", "Cuotas mensuales", "cadence", "MONTHLY", "upfrontWindowEnabled", false)).get("id").asLong());
        for (int position = 0; position < spec.firstYearSubjects().size(); position++) {
            Long subjectId = session.findIdByName(session.api().get(DemoPersona.ADMIN, "/subjects"), spec.firstYearSubjects().get(position));
            Map<String, Object> link = new LinkedHashMap<>();
            link.put("subjectId", subjectId);
            link.put("category", "MANDATORY");
            link.put("curricularYear", 1);
            link.put("curricularTerm", "FIRST");
            link.put("credits", 5);
            session.api().post(DemoPersona.ADMIN, "/programs/" + programId + "/subjects", link);
        }
    }

    private void createCohort(DemoBillingCatalog.CohortSpec spec) {
        long templateId = templateIds.get(spec.programName() + "|" + spec.year());
        long preceptorId = jdbcTemplate.queryForObject("select id from person where username = 'preceptor.demo'", Long.class);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("intake", spec.intake());
        body.put("admissionStart", spec.admissionStart().toString());
        body.put("admissionEnd", spec.admissionEnd().toString());
        body.put("cursadaStart", spec.cursadaStart().toString());
        body.put("responsiblePreceptorIds", List.of(preceptorId));
        long cohortId = session.api().post(DemoPersona.ADMIN, "/year-billing-templates/" + templateId + "/cohorts", body).get("id").asLong();
        jdbcTemplate.update("update program_cohort set opened_at = ? where id = ?", now(), cohortId);
        cohortIds.put(spec.key(), cohortId);
    }

    private long findOrCreateAnnualTerm(int year) {
        for (JsonNode term : session.api().get(DemoPersona.ADMIN, "/terms")) {
            if (term.path("year").asInt() == year && "ANNUAL".equals(term.path("type").asString(""))) {
                return term.get("id").asLong();
            }
        }
        ensureHolidaysLoaded(year);
        Map<String, Object> term = new LinkedHashMap<>();
        term.put("year", year);
        term.put("description", "Ciclo lectivo " + year);
        term.put("type", "ANNUAL");
        term.put("startDate", year + "-03-01T00:00:00");
        term.put("endDate", year + "-12-20T00:00:00");
        term.put("enrollmentStart", (year - 1) + "-12-01T00:00:00");
        term.put("enrollmentEnd", year + "-12-20T00:00:00");
        long termId = session.api().post(DemoPersona.ADMIN, "/terms", term).get("id").asLong();
        session.api().post(DemoPersona.ADMIN, "/terms/" + termId + "/enrollment/open", null);
        return termId;
    }

    private void ensureHolidaysLoaded(int year) {
        long loaded = session.api().get(DemoPersona.ADMIN, "/holidays").valueStream()
                .filter(holiday -> holiday.path("date").asString("").startsWith(year + "-")).count();
        if (loaded >= 5) {
            return;
        }
        HOLIDAYS_PER_YEAR.forEach((monthDay, name) -> {
            Outcome outcome = session.api().tryPost(DemoPersona.ADMIN, "/holidays", Map.of("date", year + "-" + monthDay, "name", name, "type", "NATIONAL"));
            if (!outcome.succeeded() && outcome.status() != 409) {
                throw new IllegalStateException("No se pudo cargar el feriado " + name + " de " + year + ": " + outcome.status());
            }
        });
    }

    private void registerStudents() {
        long institutionId = session.api().getPublic("/institutions").get(0).get("id").asLong();
        for (DemoBillingCatalog.StudentSpec student : DemoBillingCatalog.STUDENTS) {
            if (DemoPeopleSeedStep.findStudentId(session, student.username()) == null) {
                Map<String, Object> request = new LinkedHashMap<>();
                request.put("nombre", student.firstName());
                request.put("apellido", student.lastName());
                request.put("email", student.username() + "@demo.local");
                request.put("username", student.username());
                request.put("password", DemoPersona.PASSWORD);
                request.put("institutionId", institutionId);
                request.put("acceptedTerms", true);
                request.put("acceptedPrivacy", true);
                request.put("acceptedInstitutionalNotices", true);
                request.put("birthDate", "1998-05-20");
                session.api().register(request);
            }
            identityCompleter.completeIfMissing(student.username(), DemoBillingCatalog.dniOf(student));
        }
        session.studentIdsByUsername().clear();
    }

    private void configureLateFees() {
        Map<String, Object> settings = new LinkedHashMap<>();
        settings.put("gracePeriodDays", 5);
        settings.put("dailyLateFeeRatePercent", new BigDecimal("0.2"));
        settings.put("suspensionAfterDays", 180);
        settings.put("suspensionAfterInvoiceCount", 12);
        settings.put("effectiveFrom", "2025-01-15");
        session.api().post(DemoPersona.DIRECTOR, "/late-payment-settings", settings);
    }

    private void runTimeline() {
        for (YearMonth month = YearMonth.of(2025, 2); !month.isAfter(LAST_MONTH); month = month.plusMonths(1)) {
            runMonth(month);
        }
    }

    private void runMonth(YearMonth month) {
        travelTo(month.atDay(1));
        closeNight();
        participants.forEach(participant -> participant.beforeIssuance(month));
        issueMonthlyInvoices(month);
        travelTo(month.atDay(5));
        collectPayments(month);
        participants.forEach(participant -> participant.afterCollections(month));
        for (DatedEvent event : eventsOf(month)) {
            travelTo(event.date());
            event.action().run();
        }
        travelTo(month.equals(LAST_MONTH) ? FINAL_DAY : month.atDay(25));
        closeNight();
        log.info("Seed demo facturación: {} -> {} facturas", month, jdbcTemplate.queryForObject("select count(*) from invoice", Long.class));
    }

    private record DatedEvent(LocalDate date, Runnable action) {}

    private List<DatedEvent> eventsOf(YearMonth month) {
        List<DatedEvent> events = new ArrayList<>();
        for (DemoBillingCatalog.StudentSpec student : DemoBillingCatalog.STUDENTS) {
            if (YearMonth.from(student.enrollsOn()).equals(month)) {
                events.add(new DatedEvent(student.enrollsOn(), () -> enroll(student)));
            }
        }
        if (month.equals(YearMonth.of(2025, 9))) {
            events.add(new DatedEvent(LocalDate.of(2025, 9, 12), () -> rejectPendingReceiptOf(DemoBillingCatalog.Scenario.RECEIPT_REJECTED)));
        }
        if (month.equals(YearMonth.of(2025, 12))) {
            events.add(new DatedEvent(LocalDate.of(2025, 12, 10), () -> withdraw(DemoBillingCatalog.student(DemoBillingCatalog.Scenario.COHORT_CHANGE))));
            events.add(new DatedEvent(LocalDate.of(2025, 12, 15), this::prepareLectiveYear2026));
        }
        if (month.equals(YearMonth.of(2026, 6))) {
            events.add(new DatedEvent(LocalDate.of(2026, 6, 12), () -> withdraw(DemoBillingCatalog.student(DemoBillingCatalog.Scenario.WITHDRAWN_MID_YEAR))));
        }
        if (month.equals(YearMonth.of(2026, 7))) {
            events.add(new DatedEvent(LocalDate.of(2026, 7, 8), this::reenrollCohortChanger));
        }
        if (month.equals(YearMonth.of(2026, 9))) {
            events.add(new DatedEvent(LocalDate.of(2026, 9, 14), this::applyDebtBlock));
        }
        events.sort(java.util.Comparator.comparing(DatedEvent::date));
        return events;
    }

    private void closeNight() {
        session.api().post(DemoPersona.DIRECTOR, "/billing-runs/executions", null);
    }

    private void issueMonthlyInvoices(YearMonth month) {
        JsonNode simulation = session.api().post(DemoPersona.DIRECTOR, "/monthly-invoice-runs/simulations", Map.of("period", month.toString()));
        JsonNode run = session.api().post(DemoPersona.DIRECTOR, "/monthly-invoice-runs/manual-issuances",
                Map.of("period", month.toString(), "simulationRunId", simulation.get("runId").asLong()));
        long runId = run.get("id").asLong();
        List<Long> draftIds = new ArrayList<>();
        for (JsonNode group : session.api().get(DemoPersona.DIRECTOR, "/monthly-invoice-runs/" + runId + "/draft-invoices")) {
            for (JsonNode id : group.path("invoiceIds")) {
                if (!draftIds.contains(id.asLong())) {
                    draftIds.add(id.asLong());
                }
            }
        }
        log.info("Seed demo facturación: corrida {} contadores={} borradores={}", month, run.path("counters"), draftIds.size());
        if (!draftIds.isEmpty()) {
            session.api().post(DemoPersona.DIRECTOR, "/monthly-invoice-runs/" + runId + "/draft-invoices/approvals", Map.of("invoiceIds", draftIds),
                    Map.of("Idempotency-Key", "demo-billing-approval-" + month));
        }
    }

    private void enroll(DemoBillingCatalog.StudentSpec student) {
        long studentId = DemoPeopleSeedStep.findStudentId(session, student.username());
        String programName = DemoBillingCatalog.cohort(student.cohortKey()).programName();
        long enrollmentId = session.api().post(DemoPersona.ADMIN, "/students/" + studentId + "/program-enrollments",
                Map.of("programId", programIds.get(programName), "cohortId", cohortIds.get(student.cohortKey()))).get("id").asLong();
        enrollmentIds.put(student.username(), enrollmentId);
        if (!activeStudents.contains(student.username())) {
            activeStudents.add(student.username());
        }
        session.api().post(DemoPersona.ADMIN, "/program-enrollments/" + enrollmentId + "/payment-plan", Map.of("paymentPlanOptionId", planOptionIds.get(programName)));
        switch (student.scenario()) {
            case SCHOLARSHIP -> session.api().post(DemoPersona.DIRECTOR, "/program-enrollments/" + enrollmentId + "/student-discounts",
                    scholarship(new BigDecimal("40"), "2025-03", "2026-12"));
            case ENROLLMENT_FEE_EXEMPT -> session.api().post(DemoPersona.DIRECTOR, "/program-enrollments/" + enrollmentId + "/enrollment-fee-exemptions",
                    Map.of("templateId", templateIds.get(programName + "|2026"), "slot", 1, "reason", "Exención de matrícula por convenio con la municipalidad"));
            default -> { }
        }
    }

    private Map<String, Object> scholarship(BigDecimal percent, String from, String to) {
        Map<String, Object> grant = new LinkedHashMap<>();
        grant.put("type", "SCHOLARSHIP");
        grant.put("percent", percent);
        grant.put("invoiceType", "MONTHLY_INSTALLMENT");
        grant.put("fromPeriod", from);
        grant.put("toPeriod", to);
        grant.put("reason", "Beca por situación socioeconómica");
        return grant;
    }

    private void withdraw(DemoBillingCatalog.StudentSpec student) {
        session.api().post(DemoPersona.ADMIN, "/program-enrollments/" + enrollmentIds.get(student.username()) + "/withdraw",
                Map.of("effectiveDate", clockDate().toString(), "reason", "Baja a pedido del alumno por motivos laborales"));
        activeStudents.remove(student.username());
    }

    private void reenrollCohortChanger() {
        DemoBillingCatalog.StudentSpec student = DemoBillingCatalog.student(DemoBillingCatalog.Scenario.COHORT_CHANGE);
        enroll(new DemoBillingCatalog.StudentSpec(student.firstName(), student.lastName(), DemoBillingCatalog.SAFETY_2026, clockDate(), student.scenario()));
    }

    private void applyDebtBlock() {
        DemoBillingCatalog.StudentSpec blocked = DemoBillingCatalog.student(DemoBillingCatalog.Scenario.OVERDUE_BLOCKED);
        DemoBillingCatalog.StudentSpec enabled = DemoBillingCatalog.student(DemoBillingCatalog.Scenario.OVERDUE_ENABLED_BY_EXCEPTION);
        long enabledStudentId = DemoPeopleSeedStep.findStudentId(session, enabled.username());
        for (String context : List.of("SUBJECT_ENROLLMENT", "FINAL_EXAM")) {
            session.api().post(DemoPersona.DIRECTOR, "/students/" + enabledStudentId + "/debt-block-exceptions",
                    Map.of("context", context, "termId", termIds.getOrDefault(clockDate().getYear(), List.copyOf(termIds.values()).get(termIds.size() - 1)), "reason", "Plan de pagos acordado con Dirección"));
        }
        Long sectionId = sectionIds.get(DemoBillingCatalog.LOGISTICS).get(0);
        session.api().post(DemoPersona.ADMIN, "/program-enrollments/" + enrollmentIds.get(enabled.username()) + "/section-enrollments", Map.of("sectionId", sectionId));
        Outcome rejected = session.api().tryPost(DemoPersona.ADMIN, "/program-enrollments/" + enrollmentIds.get(blocked.username()) + "/section-enrollments",
                Map.of("sectionId", sectionId));
        log.info("Seed demo facturación: inscripción a materia del alumno bloqueado -> {} {}", rejected.status(), rejected.code());
    }

    private void rejectPendingReceiptOf(DemoBillingCatalog.Scenario scenario) {
        String username = DemoBillingCatalog.student(scenario).username();
        Long receiptId = pendingReceiptIds.remove(username);
        if (receiptId != null) {
            ledger.rejectReceipt(receiptId, "El comprobante no es legible, volvé a enviarlo");
        }
    }

    private LocalDate clockDate() {
        return now().toLocalDate();
    }

    private void prepareLectiveYear2026() {
        createStructure(2026);
        for (DemoBillingCatalog.ProgramSpec spec : DemoBillingCatalog.PROGRAMS) {
            createAcademicOffer(spec, termIds.get(2026));
        }
        createCohortPromotion();
    }

    private void createAcademicOffer(DemoBillingCatalog.ProgramSpec spec, long termId) {
        long programId = programIds.get(spec.name());
        long schemeId = session.findIdByName(session.api().get(DemoPersona.DIRECTOR, "/evaluation-schemes"), DemoEvaluationRegime.QUARTERLY_TWO_EXAMS_PROMOTIONAL.schemeName());
        long teacherId = 0;
        for (JsonNode instructor : session.api().get(DemoPersona.ADMIN, "/instructors")) {
            if (DemoPersona.TEACHER_FULL_NAME.equals(instructor.path("name").asString(""))) {
                teacherId = instructor.get("id").asLong();
            }
        }
        long cycleId = session.api().post(DemoPersona.ADMIN, "/academic-offering-cycles", Map.of("programId", programId, "termId", termId)).get("id").asLong();
        List<Long> ids = new ArrayList<>();
        for (String subjectName : spec.firstYearSubjects()) {
            long subjectId = session.findIdByName(session.api().get(DemoPersona.ADMIN, "/subjects"), subjectName);
            Map<String, Object> section = new LinkedHashMap<>();
            section.put("name", "Comisión A");
            section.put("subjectId", subjectId);
            section.put("capacity", 30);
            section.put("shift", "MORNING");
            long sectionId = session.api().post(DemoPersona.ADMIN, "/academic-offering-cycles/" + cycleId + "/sections", section).asLong();
            session.api().put(DemoPersona.ADMIN, "/program-sections/" + sectionId, Map.of("evaluationSchemeId", schemeId));
            session.api().post(DemoPersona.ADMIN, "/program-sections/" + sectionId + "/instructors", Map.of("instructorId", teacherId, "role", "LEAD"));
            ids.add(sectionId);
        }
        session.api().post(DemoPersona.ADMIN, "/academic-offering-cycles/" + cycleId + "/submit", null);
        session.api().post(DemoPersona.DIRECTOR, "/academic-offering-cycles/" + cycleId + "/approve", null);
        sectionIds.put(spec.name(), ids);
    }

    private void createCohortPromotion() {
        Map<String, Object> definition = new LinkedHashMap<>();
        definition.put("name", "Promoción de cohorte Logística 2026");
        definition.put("discountType", "COHORT_PROMOTION");
        definition.put("applicableInvoiceType", "MONTHLY_INSTALLMENT");
        definition.put("calculation", Map.of("type", "PROPORTIONAL", "ratePercent", 15));
        definition.put("installmentsTotal", 4);
        definition.put("availableFrom", "2026-01-01");
        definition.put("availableUntil", "2026-12-31");
        definition.put("priority", 5);
        definition.put("programId", programIds.get(DemoBillingCatalog.LOGISTICS));
        definition.put("programCohortId", cohortIds.get(DemoBillingCatalog.LOGISTICS_2026));
        definition.put("enrollmentWindowFrom", "2026-01-02");
        definition.put("enrollmentWindowTo", "2026-04-30");
        definition.put("quota", 2);
        session.api().post(DemoPersona.DIRECTOR, "/discount-definitions", definition);
    }

    private void collectPayments(YearMonth month) {
        for (String username : List.copyOf(activeStudents)) {
            DemoBillingCatalog.StudentSpec student = DemoBillingCatalog.STUDENTS.stream().filter(candidate -> candidate.username().equals(username)).findFirst().orElseThrow();
            long enrollmentId = enrollmentIds.get(username);
            long studentId = DemoPeopleSeedStep.findStudentId(session, username);
            List<JsonNode> open = ledger.collectableInvoices(enrollmentId, month.atEndOfMonth());
            if (open.isEmpty()) {
                continue;
            }
            String key = "demo-cash-" + username + "-" + month;
            switch (student.scenario()) {
                case OVERDUE_BLOCKED, OVERDUE_ENABLED_BY_EXCEPTION -> {
                    if (!month.isAfter(YearMonth.of(2026, 6))) {
                        ledger.payCash(studentId, ledger.outstandingTotal(open), key);
                    }
                }
                case ENROLLMENT_FEE_UNPAID -> { }
                case RECEIPT_APPROVED -> {
                    if (month.isBefore(LAST_MONTH)) {
                        ledger.approveReceipt(ledger.submitReceipt(username, open, clockDate()));
                    }
                }
                case RECEIPT_REJECTED -> {
                    if (month.equals(YearMonth.of(2025, 9))) {
                        pendingReceiptIds.put(username, ledger.submitReceipt(username, open, clockDate()));
                    } else {
                        ledger.payCash(studentId, ledger.outstandingTotal(open), key);
                    }
                }
                case RECEIPT_PENDING -> {
                    if (month.isBefore(YearMonth.of(2026, 11))) {
                        ledger.payCash(studentId, ledger.outstandingTotal(open), key);
                    } else if (month.equals(YearMonth.of(2026, 11))) {
                        ledger.approveReceipt(ledger.submitReceipt(username, open, clockDate()));
                    } else {
                        ledger.submitReceipt(username, open, clockDate());
                    }
                }
                case CREDIT_BALANCE -> {
                    if (month.equals(YearMonth.of(2026, 10))) {
                        BigDecimal installment = DemoBillingLedger.outstandingOf(open.get(open.size() - 1));
                        ledger.payCash(studentId, ledger.outstandingTotal(open).add(installment.multiply(BigDecimal.valueOf(3))), key);
                    } else if (month.isBefore(YearMonth.of(2026, 10))) {
                        ledger.payCash(studentId, ledger.outstandingTotal(open), key);
                    }
                }
                default -> {
                    if (!month.equals(LAST_MONTH) || PAYS_LAST_MONTH.contains(student.scenario())) {
                        ledger.payCash(studentId, ledger.outstandingTotal(open), key);
                    }
                }
            }
        }
    }
}
