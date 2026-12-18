alter table credit_note drop constraint ck_credit_note_reason;
alter table credit_note add constraint ck_credit_note_reason
    check (reason in ('BILLING_ERROR', 'CANCELLATION', 'LATE_FEE_ANNULMENT', 'WITHDRAWAL', 'LATE_FEE_CORRECTION', 'ADVANCE_ENROLLMENT_FEE_EXPIRED', 'WAITLIST_EXPIRED'));

do $$
declare
    system_address_id bigint;
begin
    if not exists (select 1 from person where document_type = 'OTHER' and dni = 'SYSTEM-BILLING') then
        insert into address (country) values ('AR') returning id into system_address_id;
        insert into person (address_id, name, last_name, dni, document_type, email, status, grant_system_access, email_verified)
        values (system_address_id, 'Sistema', 'Facturación', 'SYSTEM-BILLING', 'OTHER', 'system-billing@invalid.local', 'INACTIVE', false, false);
    end if;
end $$;
