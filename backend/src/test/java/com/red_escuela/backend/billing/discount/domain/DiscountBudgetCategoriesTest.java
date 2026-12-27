package com.red_escuela.backend.billing.discount.domain;

import com.red_escuela.backend.billing.discount.DiscountDraftBuilder;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.shared.module.DiscountBudgetCategory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-073")
class DiscountBudgetCategoriesTest {

    private static DiscountDefinition definitionOf(DiscountDraftBuilder builder) {
        return DiscountDefinition.publishDiscountDefinition(builder.build(), 1L, Instant.parse("2031-03-10T10:00:00Z"));
    }

    @Test
    void aScholarshipBelongsToInstallmentsAndToRetention() {
        assertThat(DiscountBudgetCategories.of(definitionOf(DiscountDraftBuilder.scholarship())))
                .containsExactlyInAnyOrder(DiscountBudgetCategory.INSTALLMENTS, DiscountBudgetCategory.RETENTION);
    }

    @Test
    void anIndividualDefinitionBelongsToInstallmentsOnly() {
        assertThat(DiscountBudgetCategories.of(definitionOf(DiscountDraftBuilder.individual()))).containsExactly(DiscountBudgetCategory.INSTALLMENTS);
    }

    @Test
    void anAnnualUpfrontDefinitionBelongsToFullPayment() {
        assertThat(DiscountBudgetCategories.of(definitionOf(DiscountDraftBuilder.annualUpfront()))).containsExactly(DiscountBudgetCategory.FULL_PAYMENT);
    }

    @Test
    void aCohortPromotionOfACourseBelongsToCourse() {
        assertThat(DiscountBudgetCategories.of(definitionOf(DiscountDraftBuilder.cohortPromotion().forCourse(3L)))).containsExactly(DiscountBudgetCategory.COURSE);
    }

    @Test
    void aCohortPromotionOverTheEnrollmentFeeBelongsToEnrollmentFee() {
        assertThat(DiscountBudgetCategories.of(definitionOf(DiscountDraftBuilder.cohortPromotion().forInvoiceType(InvoiceType.ENROLLMENT_FEE).withoutInstallments())))
                .containsExactly(DiscountBudgetCategory.ENROLLMENT_FEE);
    }

    @Test
    void aCohortPromotionOfAProgramOverInstallmentsBelongsToInstallments() {
        assertThat(DiscountBudgetCategories.of(definitionOf(DiscountDraftBuilder.cohortPromotion()))).containsExactly(DiscountBudgetCategory.INSTALLMENTS);
    }

    @Test
    void aPaymentMethodDefinitionBelongsToNoCategory() {
        assertThat(DiscountBudgetCategories.of(definitionOf(DiscountDraftBuilder.cohortPromotion().ofType(DiscountDefinitionType.PAYMENT_METHOD)))).isEmpty();
    }

    @Test
    void onlyAScholarshipOrAnIndividualDefinitionIsGrantableThroughThePort() {
        assertThat(DiscountBudgetCategories.isGrantableThroughPort(definitionOf(DiscountDraftBuilder.scholarship()))).isTrue();
        assertThat(DiscountBudgetCategories.isGrantableThroughPort(definitionOf(DiscountDraftBuilder.individual()))).isTrue();
        assertThat(DiscountBudgetCategories.isGrantableThroughPort(definitionOf(DiscountDraftBuilder.annualUpfront()))).isFalse();
        assertThat(DiscountBudgetCategories.isGrantableThroughPort(definitionOf(DiscountDraftBuilder.cohortPromotion()))).isFalse();
    }
}
