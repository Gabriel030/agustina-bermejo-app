alter table discount_definition add column early_payment_limit_day integer;

alter table discount_definition add constraint ck_discount_definition_early_payment_limit_day
    check ((discount_type = 'EARLY_PAYMENT') = (early_payment_limit_day is not null)
        and (early_payment_limit_day is null or early_payment_limit_day between 1 and 28));

alter table discount_definition drop constraint discount_definition_discount_type_check;
alter table discount_definition add constraint discount_definition_discount_type_check
    check (discount_type in ('SCHOLARSHIP', 'COHORT_PROMOTION', 'ANNUAL_UPFRONT', 'PAYMENT_METHOD', 'INDIVIDUAL', 'EARLY_PAYMENT'));

alter table discount_definition drop constraint ck_discount_definition_scholarship_monthly;
alter table discount_definition add constraint ck_discount_definition_scholarship_monthly
    check (discount_type not in ('SCHOLARSHIP', 'INDIVIDUAL', 'EARLY_PAYMENT') or applicable_invoice_type = 'MONTHLY_INSTALLMENT');
