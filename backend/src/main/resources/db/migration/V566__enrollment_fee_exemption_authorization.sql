alter table enrollment_fee_exemption
    add column granted_authorization_request_id bigint references authorization_request (id),
    add column revoked_authorization_request_id bigint references authorization_request (id);

alter table authorization_request drop constraint authorization_request_operation_type_enum;
alter table authorization_request
    add constraint authorization_request_operation_type_enum check (operation_type in ('ACQUIRE_COHORT_PROMOTION', 'ALLOCATE_ACCOUNT_CREDIT', 'APPROVE_BANK_TRANSFER_RECEIPT_PAYMENT', 'APPROVE_DRAFT_INVOICES', 'APPROVE_PENDING_BANK_TRANSFER_PAYMENT', 'CANCEL_CONFIGURATION_VERSION', 'CANCEL_INVOICE', 'CANCEL_INVOICES_AFTER_WITHDRAWAL', 'CANCEL_PRICE_VERSION', 'CHANGE_BILLING_CONFIGURATION', 'CHANGE_ENROLLMENT_BILLING_TEMPLATE', 'CHANGE_PRICE', 'CLOSE_DISCOUNT_DEFINITION', 'COMPLETE_REFUND', 'CREATE_DISCOUNT_DEFINITION', 'CREATE_LATE_PAYMENT_SETTINGS', 'DISCARD_ANNUAL_UPFRONT_REQUEST', 'FAIL_REFUND', 'GRANT_ENROLLMENT_FEE_EXEMPTION', 'GRANT_STUDENT_DISCOUNT', 'ISSUE_CREDIT_NOTE', 'ISSUE_INVOICE', 'ISSUE_LATE_FEE_CORRECTION_CREDIT_NOTE', 'ISSUE_LATE_FEE_DEBIT_NOTE', 'ISSUE_REFUND', 'REGISTER_ANNUAL_UPFRONT_CASH_PAYMENT', 'REGISTER_CHARGEBACK', 'REGISTER_GATEWAY_PAYMENT', 'REGISTER_PAYMENT', 'REJECT_PENDING_BANK_TRANSFER_PAYMENT', 'REQUEST_ANNUAL_UPFRONT', 'REVERSE_CHARGEBACK', 'REVOKE_BANK_TRANSFER_APPROVAL', 'REVOKE_ENROLLMENT_FEE_EXEMPTION', 'REVOKE_STUDENT_DISCOUNT', 'SUBMIT_BANK_TRANSFER_RECEIPT'));

update permission set description = description || '. Un rol con este permiso delegado crea una solicitud que el Director debe aprobar'
where code in ('enrollment.grant_enrollment_fee_exemption', 'enrollment.revoke_enrollment_fee_exemption');
