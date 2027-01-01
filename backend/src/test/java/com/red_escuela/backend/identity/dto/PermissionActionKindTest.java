package com.red_escuela.backend.identity.dto;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class PermissionActionKindTest {

    @ParameterizedTest
    @CsvSource({
            "menu.show_my_sections,VIEW",
            "academicstructure.resolution_view,VIEW",
            "notice.discount_supervision,VIEW",
            "identity.read_staff,VIEW",
            "billing.read_prices,VIEW",
            "billing.preview_refund,VIEW",
            "billing.view_amounts,VIEW",
            "certificate.templates_view,VIEW",
            "identity.export_students,CHANGE",
            "attendance.record,CHANGE",
            "billing.manage_reminder_config,CHANGE",
            "identity.manage_roles,CHANGE",
            "billing.register_cash_payment,MONEY",
            "billing.cancel_invoice,MONEY",
            "crm.manage_budget,MONEY",
            "certificate.exceptions_approve,MONEY",
            "platform.change_payment_methods,MONEY"
    })
    void classifiesThePermissionByWhatItDoes(String code, PermissionActionKind expected) {
        assertThat(PermissionActionKind.classify(code)).isEqualTo(expected);
    }
}
