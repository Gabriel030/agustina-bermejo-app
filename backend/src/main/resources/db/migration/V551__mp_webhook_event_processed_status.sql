alter table mp_webhook_received_event drop constraint ck_mp_webhook_received_event_status;
alter table mp_webhook_received_event add constraint ck_mp_webhook_received_event_status check (processing_status in ('RECEIVED', 'PROCESSED'));
create index ix_mp_webhook_received_event_status_received_at on mp_webhook_received_event (processing_status, received_at);
