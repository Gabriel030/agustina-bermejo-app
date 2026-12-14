package com.red_escuela.backend.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DemoCourseBillingSeedIT extends AbstractFullDemoSeedIT {
    private static final LocalDate SEED_DAY = LocalDate.of(2026, 12, 10);
    private static final BigDecimal DAILY_LATE_FEE = new BigDecimal("60.00");

    @Autowired
    private DemoSeedSession session;
    @Autowired
    private DemoCourseBillingSeedStep courseBillingStep;
    @Autowired
    private DemoSeedRunner seedRunner;
    @org.springframework.boot.test.web.server.LocalServerPort
    private int port;

    private long studentId(int index) {
        return DemoPeopleSeedStep.findStudentId(session, DemoPeopleSeedStep.studentUsername(index));
    }

    private long enrollmentId(int studentIndex, String courseName) {
        for (JsonNode enrollment : api.get(DemoPersona.ADMIN, "/students/" + studentId(studentIndex) + "/course-enrollments")) {
            if (courseName.equals(enrollment.path("courseName").asString(""))) {
                return enrollment.get("id").asLong();
            }
        }
        throw new AssertionError("El alumno " + studentIndex + " no tiene el curso " + courseName);
    }

    private List<JsonNode> invoicesOf(int studentIndex, String courseName) {
        List<JsonNode> invoices = new ArrayList<>();
        api.get(DemoPersona.ADMIN, "/course-enrollments/" + enrollmentId(studentIndex, courseName) + "/invoices").path("invoices").forEach(invoice -> {
            if ("MONTHLY_INSTALLMENT".equals(invoice.path("invoiceType").asString(""))) {
                invoices.add(invoice);
            }
        });
        invoices.sort((left, right) -> Long.compare(left.get("id").asLong(), right.get("id").asLong()));
        return invoices;
    }

    private static BigDecimal amount(JsonNode money) {
        return new BigDecimal(money.path("amount").asString("0"));
    }

    private static List<String> paymentStatuses(List<JsonNode> invoices) {
        return invoices.stream().map(invoice -> invoice.path("paymentStatus").asString("")).toList();
    }

    @Test
    void singlePaymentCourseHasOneInvoiceAlreadyPaidInFull() {
        List<JsonNode> invoices = invoicesOf(DemoCourseBillingSeedStep.SINGLE_PAYMENT_STUDENT, DemoCourseBillingSeedStep.SINGLE_PAYMENT_COURSE);

        assertThat(paymentStatuses(invoices)).containsExactly("PAID");
        assertThat(amount(invoices.get(0).path("totalAmount"))).isEqualByComparingTo(DemoCourseBillingSeedStep.SINGLE_PAYMENT_PRICE);
    }

    @Test
    void installmentsCourseShowsPaidOverdueAndUpcomingInstallments() {
        List<JsonNode> upToDate = invoicesOf(DemoCourseBillingSeedStep.UP_TO_DATE_STUDENT, DemoCourseBillingSeedStep.INSTALLMENTS_COURSE);
        List<JsonNode> late = invoicesOf(DemoCourseBillingSeedStep.LATE_STUDENT, DemoCourseBillingSeedStep.INSTALLMENTS_COURSE);

        assertThat(paymentStatuses(upToDate)).containsExactly("PAID", "PAID", "PAID", "PENDING");
        assertThat(paymentStatuses(late)).containsExactly("PAID", "PAID", "OVERDUE", "PENDING");
        assertThat(LocalDate.parse(late.get(2).path("dueDate").asString())).isBefore(SEED_DAY);
        assertThat(LocalDate.parse(late.get(3).path("dueDate").asString())).isAfter(SEED_DAY);
    }

    @Test
    void overdueInstallmentsAccrueLateFeesOfWholeDailyRates() {
        for (int student : List.of(DemoCourseBillingSeedStep.LATE_STUDENT, DemoCourseBillingSeedStep.ENABLED_DEBTOR_STUDENT)) {
            List<BigDecimal> fees = jdbcTemplate.queryForList(
                    "select i.total from invoice i join student_current_account a on a.id = i.student_current_account_id where a.student_id = ? and i.invoice_type = 'LATE_FEE'",
                    BigDecimal.class, studentId(student));

            assertThat(fees).isNotEmpty();
            fees.forEach(fee -> {
                assertThat(fee.signum()).isPositive();
                assertThat(fee.remainder(DAILY_LATE_FEE)).isEqualByComparingTo(BigDecimal.ZERO);
            });
        }
    }

    @Test
    void collectionRemindersWereGeneratedForTheOverdueStudents() {
        for (int student : List.of(DemoCourseBillingSeedStep.LATE_STUDENT, DemoCourseBillingSeedStep.ENABLED_DEBTOR_STUDENT)) {
            Integer reminders = jdbcTemplate.queryForObject(
                    "select count(*) from notification n join person p on p.id = n.recipient_id where n.type = 'COLLECTION_REMINDER' and p.username = ?",
                    Integer.class, DemoPeopleSeedStep.studentUsername(student));

            assertThat(reminders).isPositive();
        }
    }

    @Test
    void scholarshipFixedDiscountAndPromotionMatchThePolicyCalculation() {
        BigDecimal scholarship = DemoCourseBillingSeedStep.INSTALLMENT_PRICE.multiply(DemoCourseBillingSeedStep.SCHOLARSHIP_PERCENT).divide(new BigDecimal("100"));
        BigDecimal promotion = DemoCourseBillingSeedStep.PROMOTION_PRICE.multiply(DemoCourseBillingSeedStep.PROMOTION_PERCENT).divide(new BigDecimal("100"));

        assertDiscounts(DemoCourseBillingSeedStep.SCHOLARSHIP_STUDENT, DemoCourseBillingSeedStep.INSTALLMENTS_COURSE, DemoCourseBillingSeedStep.INSTALLMENT_PRICE, scholarship);
        assertDiscounts(DemoCourseBillingSeedStep.FIXED_DISCOUNT_STUDENT, DemoCourseBillingSeedStep.INSTALLMENTS_COURSE, DemoCourseBillingSeedStep.INSTALLMENT_PRICE,
                DemoCourseBillingSeedStep.FIXED_DISCOUNT_AMOUNT);
        assertDiscounts(DemoCourseBillingSeedStep.PROMOTION_APPLIED_STUDENT, DemoCourseBillingSeedStep.PROMOTION_COURSE, DemoCourseBillingSeedStep.PROMOTION_PRICE, promotion);
        assertDiscounts(DemoCourseBillingSeedStep.PROMOTION_MISSED_STUDENT, DemoCourseBillingSeedStep.PROMOTION_COURSE, DemoCourseBillingSeedStep.PROMOTION_PRICE, BigDecimal.ZERO);
        assertDiscounts(DemoCourseBillingSeedStep.UP_TO_DATE_STUDENT, DemoCourseBillingSeedStep.INSTALLMENTS_COURSE, DemoCourseBillingSeedStep.INSTALLMENT_PRICE, BigDecimal.ZERO);
    }

    private void assertDiscounts(int student, String course, BigDecimal listPrice, BigDecimal expectedDiscount) {
        List<JsonNode> invoices = invoicesOf(student, course);
        assertThat(invoices).isNotEmpty();
        for (JsonNode invoice : invoices) {
            assertThat(amount(invoice.path("linesTotalAmount"))).isEqualByComparingTo(listPrice);
            assertThat(amount(invoice.path("discountsTotalAmount"))).isEqualByComparingTo(expectedDiscount);
            assertThat(amount(invoice.path("totalAmount"))).isEqualByComparingTo(listPrice.subtract(expectedDiscount));
        }
    }

    @Test
    void receiptsAreLeftPendingApprovedAndRejected() {
        assertThat(receiptStatusOf(DemoCourseBillingSeedStep.PENDING_RECEIPT_STUDENT)).isEqualTo("PENDING_REVIEW");
        assertThat(receiptStatusOf(DemoCourseBillingSeedStep.APPROVED_RECEIPT_STUDENT)).isEqualTo("APPROVED");
        assertThat(receiptStatusOf(DemoCourseBillingSeedStep.REJECTED_RECEIPT_STUDENT)).isEqualTo("REJECTED");
    }

    private String receiptStatusOf(int student) {
        return jdbcTemplate.queryForObject(
                "select r.status from bank_transfer_receipt r join invoice i on i.id = r.invoice_id join student_current_account a on a.id = i.student_current_account_id where a.student_id = ?",
                String.class, studentId(student));
    }

    @Test
    void debtorIsBlockedFromEnrollingInAnotherCourseUnlessTheyHaveAnException() {
        MultiValueMap<String, Object> request = new LinkedMultiValueMap<>();
        Map.of("courseId", String.valueOf(courseIdOf(DemoCourseBillingSeedStep.PROMOTION_COURSE)), "declaredAmount", "40000", "currency", "ARS",
                "transferDate", SEED_DAY.toString(), "operationNumber", "OP-BLOCK-1", "originAccount", "0170099220000067797370", "holderName", "Titular").forEach(request::add);
        request.add("file", new ByteArrayResource("%PDF-1.4 block".getBytes(StandardCharsets.UTF_8)) {
            @Override
            public String getFilename() {
                return "comprobante.pdf";
            }
        });

        assertThatThrownBy(() -> api.postMultipart(DemoPeopleSeedStep.studentUsername(DemoCourseBillingSeedStep.LATE_STUDENT), "/me/course-enrollments", request, Map.of("Idempotency-Key", "block-late")))
                .hasMessageContaining("SUBJECT_ENROLLMENT_BLOCKED_BY_DEBT");
        JsonNode exceptions = api.get(DemoPersona.DIRECTOR, "/students/" + studentId(DemoCourseBillingSeedStep.ENABLED_DEBTOR_STUDENT) + "/debt-block-exceptions");
        assertThat(exceptions).hasSize(1);
        assertThat(exceptions.get(0).path("context").asString()).isEqualTo("SUBJECT_ENROLLMENT");
        assertThat(api.get(DemoPersona.DIRECTOR, "/students/" + studentId(DemoCourseBillingSeedStep.LATE_STUDENT) + "/debt-block-exceptions")).isEmpty();
    }

    private long courseIdOf(String name) {
        return session.findIdByName(api.get(DemoPersona.ADMIN, "/courses"), name);
    }

    @Test
    void withdrawnStudentHasTheirPendingInstallmentCancelledAndNoLaterInstallments() {
        List<JsonNode> invoices = invoicesOf(DemoCourseBillingSeedStep.WITHDRAWN_STUDENT, DemoCourseBillingSeedStep.INSTALLMENTS_COURSE);

        assertThat(paymentStatuses(invoices)).containsExactly("PAID", "CANCELLED");
        assertThat(jdbcTemplate.queryForObject("select status from course_enrollment where id = ?", String.class,
                enrollmentId(DemoCourseBillingSeedStep.WITHDRAWN_STUDENT, DemoCourseBillingSeedStep.INSTALLMENTS_COURSE))).isEqualTo("WITHDRAWN");
    }

    @Test
    void noInvoiceIsDuplicatedPerEnrollmentPeriodAndConcept() {
        List<Map<String, Object>> enrollments = jdbcTemplate.queryForList(
                "select ce.id from course_enrollment ce join course c on c.id = ce.course_id where c.name in (?, ?, ?)",
                DemoCourseBillingSeedStep.SINGLE_PAYMENT_COURSE, DemoCourseBillingSeedStep.INSTALLMENTS_COURSE, DemoCourseBillingSeedStep.PROMOTION_COURSE);
        assertThat(enrollments).hasSize(12);
        for (Map<String, Object> enrollment : enrollments) {
            Set<String> keys = new HashSet<>();
            for (JsonNode invoice : api.get(DemoPersona.ADMIN, "/course-enrollments/" + enrollment.get("id") + "/invoices").path("invoices")) {
                if ("CANCELLED".equals(invoice.path("paymentStatus").asString(""))) {
                    continue;
                }
                for (JsonNode line : invoice.path("lines")) {
                    String key = line.path("period").asString("") + "|" + line.path("feeType").asString("");
                    assertThat(keys.add(key)).as("enrollment %s duplicated %s", enrollment.get("id"), key).isTrue();
                }
            }
        }
    }

    @Test
    void seedingAgainChangesNoCounts() {
        Map<String, Integer> before = counts();

        courseBillingStep.seed(DemoDataset.of(DemoDataset.FULL));
        seedRunner.seedThroughPort(port);

        assertThat(counts()).isEqualTo(before);
        assertThat(before.get("invoice")).isPositive();
    }

    private Map<String, Integer> counts() {
        Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (String table : List.of("invoice", "student_current_account", "course_enrollment", "course", "payment", "bank_transfer_receipt", "notification")) {
            counts.put(table, jdbcTemplate.queryForObject("select count(*) from " + table, Integer.class));
        }
        return counts;
    }
}
