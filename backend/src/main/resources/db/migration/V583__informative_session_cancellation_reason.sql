alter table informative_session add column cancellation_reason varchar(500);

alter table informative_session add constraint ck_informative_session_cancellation_reason
    check (cancellation_reason is null or (status = 'CANCELLED' and length(trim(cancellation_reason)) > 0));
