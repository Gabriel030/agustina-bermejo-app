package com.red_escuela.backend.billing.discount.operation;

import com.red_escuela.backend.billing.discount.DiscountDraftBuilder;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionDraft;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionType;
import com.red_escuela.backend.billing.discount.exception.InvalidDiscountDefinitionException;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("D-576")
class EarlyPaymentDiscountDefinitionIT extends AbstractStudentDiscountIssuingIT {

    private static final String INSERT_WITH_LIMIT_DAY = """
            insert into discount_definition (name, discount_type, applicable_invoice_type, calculation, priority, status, available_from, created_by_process, direct_publication, early_payment_limit_day, created_at)
            values ('Pronto pago', ?, 'MONTHLY_INSTALLMENT', '{"type":"PROPORTIONAL","rate":"0.05"}'::jsonb, 1, 'ACTIVE', '2027-01-01', 'TEST', true, ?, now())
            """;

    @Autowired
    private CreateDiscountDefinitionOperation createDefinitionOperation;

    private final List<Long> definitionIds = new ArrayList<>();

    @BeforeEach
    void authenticateDirector() {
        authenticateAs(director);
    }

    @AfterEach
    void tearDownDefinitions() {
        jdbc.execute("alter table discount_definition_status_change disable trigger trg_discount_definition_status_change_append_only");
        try {
            definitionIds.forEach(id -> {
                jdbc.update("delete from discount_definition_status_change where discount_definition_id = ?", id);
                jdbc.update("delete from discount_definition where id = ?", id);
            });
        } finally {
            jdbc.execute("alter table discount_definition_status_change enable trigger trg_discount_definition_status_change_append_only");
        }
        definitionIds.clear();
    }

    @SuppressWarnings("unchecked")
    private DiscountDefinition createDefinition(DiscountDefinitionDraft draft) {
        DiscountDefinition definition = ((BillingOperationOutcome.Processed<DiscountDefinition>) pipeline.runOperation(createDefinitionOperation,
                CreateDiscountDefinitionCommand.byPerson(draft, director.getId(), true))).result();
        definitionIds.add(definition.getId());
        return definition;
    }

    @Test
    void anEarlyPaymentDefinitionIsStoredWithItsLimitDay() {
        DiscountDefinition definition = createDefinition(DiscountDraftBuilder.earlyPayment().named("Pronto pago de prueba").withPercent("5")
                .availableFrom(LocalDate.of(2027, 1, 1)).withEarlyPaymentLimitDay(10).build());

        assertThat(definition.getDiscountType()).isEqualTo(DiscountDefinitionType.EARLY_PAYMENT);
        assertThat(definition.getEarlyPaymentLimitDay()).isEqualTo(10);
        assertThat(jdbc.queryForObject("select early_payment_limit_day from discount_definition where id = ?", Integer.class, definition.getId())).isEqualTo(10);
    }

    @Test
    void anEarlyPaymentDefinitionWithoutLimitDayIsRejectedAndNothingIsStored() {
        long before = jdbc.queryForObject("select count(*) from discount_definition", Long.class);
        DiscountDefinitionDraft withoutLimitDay = DiscountDraftBuilder.earlyPayment().withPercent("5").withEarlyPaymentLimitDay(null).build();

        assertThatThrownBy(() -> createDefinition(withoutLimitDay)).isInstanceOf(InvalidDiscountDefinitionException.class);

        assertThat(jdbc.queryForObject("select count(*) from discount_definition", Long.class)).isEqualTo(before);
    }

    @Test
    void theDatabaseAcceptsAnEarlyPaymentOnTheLastLimitDay() {
        jdbc.update(INSERT_WITH_LIMIT_DAY, "EARLY_PAYMENT", 28);
        Long id = jdbc.queryForObject("select id from discount_definition where early_payment_limit_day = 28", Long.class);
        definitionIds.add(id);

        assertThat(id).isNotNull();
    }

    @Test
    void theDatabaseRejectsAnEarlyPaymentWithoutLimitDay() {
        assertThatThrownBy(() -> jdbc.update(INSERT_WITH_LIMIT_DAY, "EARLY_PAYMENT", null)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theDatabaseRejectsALimitDayOutsideTheMonthRange() {
        assertThatThrownBy(() -> jdbc.update(INSERT_WITH_LIMIT_DAY, "EARLY_PAYMENT", 29)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theDatabaseRejectsAnEarlyPaymentOnAnnualUpfront() {
        assertThatThrownBy(() -> jdbc.update(INSERT_WITH_LIMIT_DAY.replace("'MONTHLY_INSTALLMENT'", "'ANNUAL_UPFRONT'"), "EARLY_PAYMENT", 10)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void theDatabaseRejectsALimitDayOnAnotherType() {
        assertThatThrownBy(() -> jdbc.update(INSERT_WITH_LIMIT_DAY, "ANNUAL_UPFRONT", 10)).isInstanceOf(DataIntegrityViolationException.class);
    }
}
