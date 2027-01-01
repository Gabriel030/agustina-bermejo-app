package com.red_escuela.backend.billing.payment.operation;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.billing.support.PriceFixtures;
import com.red_escuela.backend.testsupport.TermFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ForeignInvoiceReceiptAccessIT extends AbstractBankTransferReceiptHttpIT {

    private static final long MISSING_ID = 999_999L;

    @Test
    void anotherStudentCannotSubmitATransferReceiptOverAForeignInvoice() throws Exception {
        Debtor owner = debtor();
        Long invoiceId = invoiceOf(owner, "80000.00", TODAY.minusDays(5));
        Debtor stranger = debtor();

        MvcResult foreign = mockMvc.perform(ownSubmission(stranger, List.of(invoiceId), "80000.00").request())
                .andExpect(status().isNotFound()).andReturn();
        MvcResult missing = mockMvc.perform(ownSubmission(stranger, List.of(MISSING_ID), "80000.00").request())
                .andExpect(status().isNotFound()).andReturn();

        assertThat(bodyOf(foreign).get("code")).isEqualTo(bodyOf(missing).get("code"));
        assertNothingStored(owner, stranger);
        mockMvc.perform(ownSubmission(owner, List.of(invoiceId), "80000.00").request()).andExpect(status().isCreated());
    }

    @Test
    void anotherStudentCannotAttachAReceiptToAForeignInvoice() throws Exception {
        Debtor owner = debtor();
        Long invoiceId = invoiceOf(owner, "80000.00", TODAY.minusDays(5));
        Debtor stranger = debtor();

        MvcResult foreign = attachReceipt(stranger, invoiceId);
        MvcResult missing = attachReceipt(stranger, MISSING_ID);

        assertThat(foreign.getResponse().getStatus()).as(foreign.getResponse().getContentAsString()).isEqualTo(404);
        assertThat(missing.getResponse().getStatus()).isEqualTo(404);
        assertThat(bodyOf(foreign).get("code")).isEqualTo(bodyOf(missing).get("code"));
        assertNothingStored(owner, stranger);
        MvcResult own = attachReceipt(owner, invoiceId);
        assertThat(own.getResponse().getStatus()).as(own.getResponse().getContentAsString()).isEqualTo(201);
    }

    @Test
    void courseRequestCannotCoverAForeignInvoice() throws Exception {
        Debtor owner = debtor();
        Long foreignInvoiceId = invoiceOf(owner, "80000.00", TODAY.minusDays(5));
        Debtor stranger = debtor();
        Course course = persistPricedCourse();

        MvcResult result = mockMvc.perform(multipart("/me/course-enrollments")
                        .file(pdfFile("foreign-course-" + System.nanoTime()))
                        .param("courseId", course.getId().toString())
                        .param("invoiceIds", foreignInvoiceId.toString())
                        .param("declaredAmount", "95000.00")
                        .param("currency", "ARS")
                        .param("transferDate", "2027-03-09")
                        .param("operationNumber", nextOperationNumber())
                        .param("originAccount", "0170099220000067797370")
                        .param("holderName", "Ana Perez")
                        .header("Idempotency-Key", nextKey())
                        .header("Authorization", "Bearer " + studentTokenOf(stranger)))
                .andReturn();

        assertThat(result.getResponse().getStatus()).as(result.getResponse().getContentAsString()).isEqualTo(404);
        assertNothingStored(owner, stranger);
        assertThat(jdbc.queryForObject("select count(*) from course_enrollment_application where student_id = ?", Long.class,
                stranger.studentId())).isZero();
    }

    private MvcResult attachReceipt(Debtor student, Long invoiceId) throws Exception {
        return mockMvc.perform(multipart("/me/invoices/{id}/bank-transfer-receipts", invoiceId)
                .file(new MockMultipartFile("comprobante", "comprobante.pdf", "application/pdf",
                        pdfBytes("attached-" + System.nanoTime())))
                .header("Authorization", "Bearer " + studentTokenOf(student))).andReturn();
    }

    private void assertNothingStored(Debtor owner, Debtor stranger) {
        assertThat(paymentsOf(owner.accountId())).isZero();
        assertThat(paymentsOf(stranger.accountId())).isZero();
        assertThat(filesStoredFor(owner.studentId())).isZero();
        assertThat(filesStoredFor(stranger.studentId())).isZero();
    }

    private Course persistPricedCourse() {
        return inTransaction(() -> {
            Term term = TermFixtures.newTerm();
            term.setYear(2027);
            term.setStatus(StatusType.ACTIVE);
            entityManager.persist(term);
            Course course = new Course();
            course.setVisibleInCatalog(true);
            course.setName("Curso " + System.nanoTime());
            course.setTerm(term);
            course.setCapacity(20);
            course.setIsActive(StatusType.ACTIVE);
            entityManager.persist(course);
            PriceFixtures.persistPriceVersion(null, course.getId(), FeeType.MONTHLY_INSTALLMENT, "Precio de prueba", ars("15000.00"),
                    TODAY.minusDays(30), newStaffPerson().getId());
            openEditionFor(course);
            return course;
        });
    }
}
