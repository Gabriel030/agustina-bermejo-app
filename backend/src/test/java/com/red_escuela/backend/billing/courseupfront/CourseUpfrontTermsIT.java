package com.red_escuela.backend.billing.courseupfront;

import com.red_escuela.backend.billing.collections.service.AbstractOverdueContactIT;
import com.red_escuela.backend.billing.courseupfront.domain.CourseUpfrontTerms;
import com.red_escuela.backend.billing.courseupfront.dto.AcceptCourseUpfrontTermsRequest;
import com.red_escuela.backend.billing.courseupfront.dto.CourseUpfrontTermsResponse;
import com.red_escuela.backend.billing.courseupfront.exception.CourseUpfrontTermsNotAcceptedException;
import com.red_escuela.backend.billing.courseupfront.usecase.CourseUpfrontTermsUseCase;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.exception.NotFoundException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Tag("D-309")
class CourseUpfrontTermsIT extends AbstractOverdueContactIT {

    private static final String DECIDED_TEXT = "Si te das de baja, no se te devuelve ni se acredita nada de lo que ya pagaste de este curso.";

    @Autowired
    private CourseUpfrontTermsUseCase terms;

    private Invoice upfrontInvoiceOf(Student student) {
        Invoice invoice = installmentDueOn(newCourseEnrollment(student), MARCH_ELEVENTH);
        jdbc.update("update invoice set issuing_reason = 'COURSE_UPFRONT_RUN' where id = ?", invoice.getId());
        return invoice;
    }

    private static AcceptCourseUpfrontTermsRequest acceptance() {
        return new AcceptCourseUpfrontTermsRequest(true, CourseUpfrontTerms.VERSION);
    }

    @Test
    @Tag("D-309")
    void aSinglePaymentCourseCannotBePaidUntilTheStudentAcceptsTheCondition() {
        Student student = newStudent();
        Invoice invoice = upfrontInvoiceOf(student);

        assertThatThrownBy(() -> terms.requireAcceptedToPay(student.getId(), List.of(invoice.getId())))
                .isInstanceOf(CourseUpfrontTermsNotAcceptedException.class);
        CourseUpfrontTermsResponse offered = terms.termsOfOwnInvoice(student.getId(), invoice.getId());

        assertThat(offered.required()).isTrue();
        assertThat(offered.text()).isEqualTo(DECIDED_TEXT);
        assertThat(offered.acceptedAt()).isNull();
    }

    @Test
    @Tag("D-309")
    void theAcceptanceRecordsDatePersonTextAndVersionOnceAndAllowsThePayment() {
        Student student = newStudent();
        Invoice invoice = upfrontInvoiceOf(student);
        Long personId = student.getPerson().getId();

        terms.acceptTermsOfOwnInvoice(student.getId(), personId, invoice.getId(), acceptance());
        CourseUpfrontTermsResponse accepted = terms.acceptTermsOfOwnInvoice(student.getId(), personId, invoice.getId(), acceptance());

        assertThat(accepted.acceptedAt()).isNotNull();
        assertThatCode(() -> terms.requireAcceptedToPay(student.getId(), List.of(invoice.getId()))).doesNotThrowAnyException();
        List<Map<String, Object>> rows = jdbc.queryForList(
                "select a.* from course_upfront_acceptance a join invoice_line l on l.course_enrollment_id = a.course_enrollment_id where l.invoice_id = ?",
                invoice.getId());
        assertThat(rows).singleElement().satisfies(row -> {
            assertThat(row.get("accepted_by_person_id")).isEqualTo(personId);
            assertThat(row.get("terms_text")).isEqualTo(DECIDED_TEXT);
            assertThat(row.get("terms_version")).isEqualTo("v1");
        });
    }

    @Test
    @Tag("D-309")
    void anUncheckedOrOutdatedAcceptanceIsRejected() {
        Student student = newStudent();
        Invoice invoice = upfrontInvoiceOf(student);
        Long personId = student.getPerson().getId();

        assertThatThrownBy(() -> terms.acceptTermsOfOwnInvoice(student.getId(), personId, invoice.getId(),
                new AcceptCourseUpfrontTermsRequest(false, CourseUpfrontTerms.VERSION))).isInstanceOf(CourseUpfrontTermsNotAcceptedException.class);
        assertThatThrownBy(() -> terms.acceptTermsOfOwnInvoice(student.getId(), personId, invoice.getId(),
                new AcceptCourseUpfrontTermsRequest(true, "v0"))).isInstanceOf(CourseUpfrontTermsNotAcceptedException.class);
    }

    @Test
    @Tag("D-309")
    void aMonthlyInstallmentOfACourseAsksForNothingAndAnotherStudentSeesNoInvoice() {
        Student student = newStudent();
        Invoice monthly = installmentDueOn(newCourseEnrollment(student), MARCH_ELEVENTH);
        Student other = newStudent();

        assertThat(terms.termsOfOwnInvoice(student.getId(), monthly.getId()).required()).isFalse();
        assertThatCode(() -> terms.requireAcceptedToPay(student.getId(), List.of(monthly.getId()))).doesNotThrowAnyException();
        assertThatThrownBy(() -> terms.termsOfOwnInvoice(other.getId(), monthly.getId())).isInstanceOf(NotFoundException.class);
    }
}
