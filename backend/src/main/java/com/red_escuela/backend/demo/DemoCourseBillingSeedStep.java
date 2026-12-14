package com.red_escuela.backend.demo;

import com.red_escuela.backend.identity.api.CohortResponsibleAssigner;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("demo")
public class DemoCourseBillingSeedStep implements DemoSeedStep, DemoBillingTimelineParticipant {
    public static final int STEP_ORDER = 60;

    public static final String SINGLE_PAYMENT_COURSE = "Taller de pago único (demo de facturación)";
    public static final String INSTALLMENTS_COURSE = "Curso en cuotas (demo de facturación)";
    public static final String PROMOTION_COURSE = "Curso con promoción de inscripción (demo de facturación)";

    public static final int SINGLE_PAYMENT_STUDENT = 37;
    public static final int UP_TO_DATE_STUDENT = 26;
    public static final int LATE_STUDENT = 27;
    public static final int ENABLED_DEBTOR_STUDENT = 28;
    public static final int SCHOLARSHIP_STUDENT = 29;
    public static final int FIXED_DISCOUNT_STUDENT = 30;
    public static final int WITHDRAWN_STUDENT = 31;
    public static final int PENDING_RECEIPT_STUDENT = 32;
    public static final int APPROVED_RECEIPT_STUDENT = 33;
    public static final int REJECTED_RECEIPT_STUDENT = 34;
    public static final int PROMOTION_APPLIED_STUDENT = 35;
    public static final int PROMOTION_MISSED_STUDENT = 36;

    public static final BigDecimal SINGLE_PAYMENT_PRICE = new BigDecimal("60000");
    public static final BigDecimal INSTALLMENT_PRICE = new BigDecimal("30000");
    public static final BigDecimal PROMOTION_PRICE = new BigDecimal("40000");
    public static final BigDecimal PROMOTION_PERCENT = new BigDecimal("20");
    public static final BigDecimal SCHOLARSHIP_PERCENT = new BigDecimal("50");
    public static final BigDecimal FIXED_DISCOUNT_AMOUNT = new BigDecimal("5000");

    private static final Logger log = LoggerFactory.getLogger(DemoCourseBillingSeedStep.class);
    private static final YearMonth SETUP_MONTH = YearMonth.of(2026, 3);
    private static final YearMonth FIRST_MONTH = YearMonth.of(2026, 9);
    private static final YearMonth SECOND_MONTH = YearMonth.of(2026, 10);
    private static final YearMonth THIRD_MONTH = YearMonth.of(2026, 11);
    private static final YearMonth CURRENT_MONTH = YearMonth.of(2026, 12);
    private static final int PROMOTION_DAYS = 10;
    private static final String CURRENCY = "ARS";

    private final DemoSeedSession session;
    private final JdbcTemplate jdbcTemplate;
    private final CohortResponsibleAssigner preceptorAssigner;
    private final CurrentBillingModePort billingMode;
    private int operationSequence;
    private Scenario scenario;

    public DemoCourseBillingSeedStep(DemoSeedSession session, JdbcTemplate jdbcTemplate,
                                     CohortResponsibleAssigner preceptorAssigner, CurrentBillingModePort billingMode) {
        this.session = session;
        this.jdbcTemplate = jdbcTemplate;
        this.preceptorAssigner = preceptorAssigner;
        this.billingMode = billingMode;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "facturación de cursos";
    }

    @Override
    public void seed(DemoDataset dataset) {
        if (!DemoDataset.FULL.equals(dataset.name())) {
            log.info("Seed demo: facturación de cursos solo con el dataset full");
            return;
        }
        if (billingMode.currentMode() != BillingMode.FULL) {
            log.info("Seed demo: facturación de cursos requiere el módulo de facturación en modo FULL, no se siembra");
            return;
        }
        if (session.findIdByName(session.api().get(DemoPersona.ADMIN, "/courses"), SINGLE_PAYMENT_COURSE) != null) {
            log.info("Seed demo: la facturación de cursos ya está sembrada");
            return;
        }
        scenario = new Scenario();
    }

    @Override
    public void beforeIssuance(YearMonth month) {
        if (scenario == null) {
            return;
        }
        if (month.equals(SETUP_MONTH)) {
            scenario.setUp();
        } else if (month.equals(FIRST_MONTH)) {
            scenario.startFirstMonth();
        } else if (month.equals(SECOND_MONTH)) {
            scenario.startSecondMonth();
        }
    }

    @Override
    public void afterCollections(YearMonth month) {
        if (scenario == null) {
            return;
        }
        if (month.equals(FIRST_MONTH)) {
            scenario.collectFirstMonth();
        } else if (month.equals(SECOND_MONTH)) {
            scenario.collectSecondMonth();
        } else if (month.equals(THIRD_MONTH)) {
            scenario.collectThirdMonth();
        } else if (month.equals(CURRENT_MONTH)) {
            scenario.collectCurrentMonth();
        }
    }

    private final class Scenario {
        private final Map<Integer, Long> enrollmentIdsByStudent = new LinkedHashMap<>();
        private long singleCourseId;
        private long installmentsCourseId;
        private long promotionCourseId;

        void setUp() {
            singleCourseId = createCourse(SINGLE_PAYMENT_COURSE, 1, SINGLE_PAYMENT_PRICE);
            installmentsCourseId = createCourse(INSTALLMENTS_COURSE, 6, INSTALLMENT_PRICE);
            promotionCourseId = createCourse(PROMOTION_COURSE, 3, PROMOTION_PRICE);
            session.api().put(DemoPersona.DIRECTOR, "/courses/" + promotionCourseId + "/catalog-visibility", Map.of("visible", true));
            for (int student : installmentsStudents()) {
                enroll(student, installmentsCourseId);
            }
            enroll(SINGLE_PAYMENT_STUDENT, singleCourseId);
            createPromotion();
            enroll(PROMOTION_APPLIED_STUDENT, promotionCourseId);
        }

        void startFirstMonth() {
            enableLateFeeCharging();
            for (int student : installmentsStudents()) {
                selectPlan(student, installmentsCourseId);
            }
            selectPlan(PROMOTION_APPLIED_STUDENT, promotionCourseId);
            grantDiscounts();
        }

        void collectFirstMonth() {
            for (int student : List.of(UP_TO_DATE_STUDENT, LATE_STUDENT, ENABLED_DEBTOR_STUDENT, SCHOLARSHIP_STUDENT, FIXED_DISCOUNT_STUDENT,
                    WITHDRAWN_STUDENT, PENDING_RECEIPT_STUDENT, APPROVED_RECEIPT_STUDENT, REJECTED_RECEIPT_STUDENT, PROMOTION_APPLIED_STUDENT)) {
                payInvoices(student, 1);
            }
        }

        void startSecondMonth() {
            selectPlan(SINGLE_PAYMENT_STUDENT, singleCourseId);
            enroll(PROMOTION_MISSED_STUDENT, promotionCourseId);
            selectPlan(PROMOTION_MISSED_STUDENT, promotionCourseId);
        }

        void collectSecondMonth() {
            withdraw(WITHDRAWN_STUDENT);
            for (int student : List.of(SINGLE_PAYMENT_STUDENT, UP_TO_DATE_STUDENT, LATE_STUDENT, ENABLED_DEBTOR_STUDENT, SCHOLARSHIP_STUDENT, FIXED_DISCOUNT_STUDENT,
                    PENDING_RECEIPT_STUDENT, APPROVED_RECEIPT_STUDENT, REJECTED_RECEIPT_STUDENT, PROMOTION_APPLIED_STUDENT, PROMOTION_MISSED_STUDENT)) {
                payInvoices(student, 1);
            }
        }

        void collectThirdMonth() {
            for (int student : List.of(UP_TO_DATE_STUDENT, SCHOLARSHIP_STUDENT, FIXED_DISCOUNT_STUDENT, PENDING_RECEIPT_STUDENT, APPROVED_RECEIPT_STUDENT,
                    REJECTED_RECEIPT_STUDENT, PROMOTION_APPLIED_STUDENT, PROMOTION_MISSED_STUDENT)) {
                payInvoices(student, 1);
            }
        }

        void collectCurrentMonth() {
            grantDebtBlockException(ENABLED_DEBTOR_STUDENT);
            submitReceipt(PENDING_RECEIPT_STUDENT);
            long approved = submitReceipt(APPROVED_RECEIPT_STUDENT);
            long rejected = submitReceipt(REJECTED_RECEIPT_STUDENT);
            session.api().post(DemoPersona.DIRECTOR, "/bank-transfer-receipts/" + approved + "/approve", null);
            session.api().post(DemoPersona.DIRECTOR, "/bank-transfer-receipts/" + rejected + "/reject",
                    Map.of("rejectionReason", "El comprobante no coincide con el importe de la cuota"));
        }

        private void enableLateFeeCharging() {
            jdbcTemplate.update("update configuration_version set config_values = config_values || jsonb_build_object('lateFeeChargingEnabled', true) where scope = 'LATE_PAYMENT'");
        }

        private List<Integer> installmentsStudents() {
            return List.of(UP_TO_DATE_STUDENT, LATE_STUDENT, ENABLED_DEBTOR_STUDENT, SCHOLARSHIP_STUDENT, FIXED_DISCOUNT_STUDENT,
                    WITHDRAWN_STUDENT, PENDING_RECEIPT_STUDENT, APPROVED_RECEIPT_STUDENT, REJECTED_RECEIPT_STUDENT);
        }

        private long createCourse(String name, int durationMonths, BigDecimal price) {
            long termId = annualTermId();
            long preceptorId = jdbcTemplate.queryForObject("select id from person where username = 'preceptor2.demo'", Long.class);
            long instructorId = leadInstructorId();
            Map<String, Object> course = new LinkedHashMap<>();
            course.put("name", name);
            course.put("termId", termId);
            course.put("schedule", "Sábados de 10:00 a 12:00");
            course.put("capacity", 40);
            course.put("price", money(price));
            course.put("durationMonths", durationMonths);
            course.put("teachingMode", "ONLINE");
            course.put("responsiblePreceptorIds", List.of(preceptorId));
            long courseId = session.api().post(DemoPersona.ADMIN, "/courses", course).get("id").asLong();
            long cycleId = session.api().post(DemoPersona.ADMIN, "/academic-offering-cycles", Map.of("courseId", courseId, "termId", termId)).get("id").asLong();
            DemoEvaluationRegime regime = DemoEvaluationRegime.ANNUAL_FOUR_EXAMS_NO_FINAL;
            long schemeId = session.findIdByName(session.api().get(DemoPersona.DIRECTOR, "/evaluation-schemes"), regime.schemeName());
            long moduleId = session.api().post(DemoPersona.ADMIN, "/courses/" + courseId + "/subjects",
                    Map.of("name", "Módulo único", "sortOrder", 1, "evaluationSchemeId", schemeId, "periodType", regime.periodType())).get("id").asLong();
            Map<String, Object> section = new LinkedHashMap<>();
            section.put("name", "Comisión única");
            section.put("courseSubjectId", moduleId);
            section.put("capacity", 40);
            section.put("shift", "MORNING");
            long sectionId = session.api().post(DemoPersona.ADMIN, "/academic-offering-cycles/" + cycleId + "/sections", section).asLong();
            session.api().post(DemoPersona.ADMIN, "/course-sections/" + sectionId + "/instructors", Map.of("instructorId", instructorId, "role", "LEAD"));
            preceptorAssigner.assignToCourseSection(sectionId, List.of(preceptorId), preceptorId);
            session.api().post(DemoPersona.ADMIN, "/academic-offering-cycles/" + cycleId + "/submit", null);
            session.api().post(DemoPersona.DIRECTOR, "/academic-offering-cycles/" + cycleId + "/approve", null);
            session.api().post(DemoPersona.DIRECTOR, "/courses/" + courseId + "/payment-plan-options",
                    Map.of("description", "Cuotas mensuales", "cadence", "MONTHLY", "upfrontWindowEnabled", false));
            return courseId;
        }

        private long annualTermId() {
            for (JsonNode term : session.api().get(DemoPersona.ADMIN, "/terms")) {
                if (term.path("year").asInt() == 2026 && "ANNUAL".equals(term.path("type").asString(""))) {
                    return term.get("id").asLong();
                }
            }
            throw new IllegalStateException("No existe el ciclo lectivo 2026");
        }

        private long leadInstructorId() {
            for (JsonNode instructor : session.api().get(DemoPersona.ADMIN, "/instructors")) {
                if (DemoPersona.TEACHER_FULL_NAME.equals(instructor.path("name").asString(""))) {
                    return instructor.get("id").asLong();
                }
            }
            throw new IllegalStateException("No existe el perfil de docente de " + DemoPersona.TEACHER);
        }

        private long studentId(int index) {
            return DemoPeopleSeedStep.findStudentId(session, DemoPeopleSeedStep.studentUsername(index));
        }

        private void enroll(int studentIndex, long courseId) {
            long enrollmentId = session.api().post(DemoPersona.ADMIN, "/students/" + studentId(studentIndex) + "/course-enrollments",
                    Map.of("courseId", courseId)).get("id").asLong();
            enrollmentIdsByStudent.put(studentIndex, enrollmentId);
        }

        private void selectPlan(int studentIndex, long courseId) {
            long optionId = jdbcTemplate.queryForObject("select id from payment_plan_option where course_id = ? and cadence = 'MONTHLY'", Long.class, courseId);
            session.api().post(DemoPersona.ADMIN, "/course-enrollments/" + enrollmentIdsByStudent.get(studentIndex) + "/payment-plan",
                    Map.of("paymentPlanOptionId", optionId));
        }

        private void createPromotion() {
            Map<String, Object> benefit = new LinkedHashMap<>();
            benefit.put("feeType", "MONTHLY_INSTALLMENT");
            benefit.put("value", Map.of("type", "PROPORTIONAL", "ratePercent", PROMOTION_PERCENT));
            Map<String, Object> promotion = new LinkedHashMap<>();
            promotion.put("description", "Promoción de inscripción temprana");
            promotion.put("eligibilityValidFrom", ApplicationTime.today().toString());
            promotion.put("eligibilityValidTo", ApplicationTime.today().plusDays(PROMOTION_DAYS).toString());
            promotion.put("benefits", List.of(benefit));
            session.api().post(DemoPersona.DIRECTOR, "/courses/" + promotionCourseId + "/promotions", promotion);
        }

        private void grantDiscounts() {
            Map<String, Object> scholarship = new LinkedHashMap<>();
            scholarship.put("type", "SCHOLARSHIP");
            scholarship.put("percent", SCHOLARSHIP_PERCENT);
            scholarship.put("fromPeriod", FIRST_MONTH.toString());
            scholarship.put("reason", "Beca por situación económica");
            session.api().post(DemoPersona.DIRECTOR, "/course-enrollments/" + enrollmentIdsByStudent.get(SCHOLARSHIP_STUDENT) + "/student-discounts", scholarship);
            Map<String, Object> fixed = new LinkedHashMap<>();
            fixed.put("type", "INDIVIDUAL");
            fixed.put("amount", money(FIXED_DISCOUNT_AMOUNT));
            fixed.put("invoiceType", "MONTHLY_INSTALLMENT");
            fixed.put("fromPeriod", FIRST_MONTH.toString());
            fixed.put("toPeriod", CURRENT_MONTH.toString());
            fixed.put("reason", "Descuento por convenio con una empresa");
            session.api().post(DemoPersona.DIRECTOR, "/course-enrollments/" + enrollmentIdsByStudent.get(FIXED_DISCOUNT_STUDENT) + "/student-discounts", fixed);
        }

        private List<JsonNode> openInvoices(int studentIndex) {
            List<JsonNode> open = new ArrayList<>();
            JsonNode invoices = session.api().get(DemoPersona.ADMIN, "/course-enrollments/" + enrollmentIdsByStudent.get(studentIndex) + "/invoices").path("invoices");
            for (JsonNode invoice : invoices) {
                if ("ISSUED".equals(invoice.path("documentStatus").asString("")) && new BigDecimal(invoice.path("outstandingAmount").path("amount").asString("0")).signum() > 0) {
                    open.add(invoice);
                }
            }
            open.sort((left, right) -> left.path("dueDate").asString("").compareTo(right.path("dueDate").asString("")));
            return open;
        }

        private void payInvoices(int studentIndex, int count) {
            List<JsonNode> open = openInvoices(studentIndex);
            BigDecimal total = BigDecimal.ZERO;
            for (JsonNode invoice : open.subList(0, Math.min(count, open.size()))) {
                total = total.add(new BigDecimal(invoice.path("outstandingAmount").path("amount").asString("0")));
            }
            if (total.signum() == 0) {
                return;
            }
            long studentId = studentId(studentIndex);
            String fingerprint = session.api().post(DemoPersona.ADMIN, "/students/" + studentId + "/cash-payments/preview", Map.of("amount", money(total)))
                    .get("previewFingerprint").asString();
            Map<String, Object> payment = new LinkedHashMap<>();
            payment.put("amount", money(total));
            payment.put("paidOn", ApplicationTime.today().toString());
            payment.put("receiptNumber", "DEMO-" + String.format("%05d", ++operationSequence));
            payment.put("previewFingerprint", fingerprint);
            session.api().post(DemoPersona.ADMIN, "/students/" + studentId + "/cash-payments", payment,
                    Map.of("Idempotency-Key", "demo-course-billing-cash-" + operationSequence));
        }

        private void withdraw(int studentIndex) {
            session.api().post(DemoPersona.ADMIN, "/course-enrollments/" + enrollmentIdsByStudent.get(studentIndex) + "/withdraw",
                    Map.of("reason", "El alumno dejó el curso por motivos laborales"));
            for (JsonNode invoice : openInvoices(studentIndex)) {
                session.api().post(DemoPersona.DIRECTOR, "/invoices/" + invoice.get("id").asLong() + "/cancellations",
                        Map.of("reason", "CANCELLATION", "justification", "Baja del alumno: se anulan las cuotas pendientes"));
            }
        }

        private void grantDebtBlockException(int studentIndex) {
            session.api().post(DemoPersona.DIRECTOR, "/students/" + studentId(studentIndex) + "/debt-block-exceptions",
                    Map.of("context", "SUBJECT_ENROLLMENT", "termId", annualTermId(), "reason", "Plan de pagos acordado con Administración"));
        }

        private long submitReceipt(int studentIndex) {
            List<JsonNode> open = openInvoices(studentIndex);
            JsonNode invoice = open.get(0);
            String amount = invoice.path("outstandingAmount").path("amount").asString();
            MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
            parts.add("invoiceIds", invoice.get("id").asString());
            parts.add("declaredAmount", amount);
            parts.add("currency", CURRENCY);
            parts.add("transferDate", ApplicationTime.today().toString());
            parts.add("operationNumber", "OP-DEMO-" + String.format("%05d", ++operationSequence));
            parts.add("originAccount", "0170099220000067797370");
            parts.add("holderName", "Titular de la cuenta");
            String key = "demo-course-billing-receipt-" + operationSequence;
            parts.add("file", new ByteArrayResource(("%PDF-1.4 " + key).getBytes(StandardCharsets.UTF_8)) {
                @Override
                public String getFilename() {
                    return "comprobante.pdf";
                }
            });
            JsonNode response = session.api().postMultipart(DemoPersona.ADMIN, "/students/" + studentId(studentIndex) + "/bank-transfer-receipts", parts,
                    Map.of("Idempotency-Key", key));
            return response.path("receiptId").asLong(response.path("id").asLong());
        }
    }

    private static Map<String, Object> money(BigDecimal amount) {
        return Map.of("amount", amount.toPlainString(), "currency", CURRENCY);
    }
}
