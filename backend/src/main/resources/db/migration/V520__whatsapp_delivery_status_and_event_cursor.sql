alter table notification_delivery drop constraint notification_delivery_status_check;
alter table notification_delivery add constraint notification_delivery_status_enum
    check (status in ('QUEUED', 'SENT', 'SENT_SIMULATED', 'DELIVERED', 'READ', 'SUPPRESSED', 'DEFERRED', 'DISCARDED', 'FAILED')) not valid;

create index idx_notification_delivery_provider_message
    on notification_delivery (channel, provider_message_id)
    where provider_message_id is not null;

create table whatsapp_event_cursor (
    id smallint primary key,
    last_event_at timestamptz not null,
    constraint whatsapp_event_cursor_single_row check (id = 1)
);
