alter table feedback_submission add column outbox_message_id uuid;

create unique index uk_feedback_submission_outbox_message on feedback_submission (outbox_message_id) where outbox_message_id is not null;

alter table feedback_attachment add column uploaded_at timestamptz;

create index feedback_attachment_pending_upload on feedback_attachment (submission_id) where uploaded_at is null;
