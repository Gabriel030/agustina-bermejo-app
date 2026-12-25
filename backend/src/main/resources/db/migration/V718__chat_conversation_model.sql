create table chat_conversation (
    id bigserial primary key,
    direct_pair_key varchar(41) not null,
    last_message_number bigint not null default 0,
    last_activity_at timestamptz not null,
    created_by_person_id bigint not null,
    created_at timestamptz not null,
    constraint uk_chat_conversation_direct_pair_key unique (direct_pair_key),
    constraint fk_chat_conversation_created_by foreign key (created_by_person_id) references person (id),
    constraint ck_chat_conversation_last_message_number check (last_message_number >= 0)
);

create index idx_chat_conversation_created_by on chat_conversation (created_by_person_id);

create table chat_conversation_participant (
    id bigserial primary key,
    conversation_id bigint not null,
    person_id bigint not null,
    joined_at timestamptz not null,
    constraint uk_chat_conversation_participant unique (conversation_id, person_id),
    constraint fk_chat_conversation_participant_conversation foreign key (conversation_id) references chat_conversation (id),
    constraint fk_chat_conversation_participant_person foreign key (person_id) references person (id)
);

create index idx_chat_conversation_participant_person on chat_conversation_participant (person_id, conversation_id);

create table chat_message (
    id bigserial primary key,
    conversation_id bigint not null,
    message_number bigint not null,
    sender_person_id bigint not null,
    client_key varchar(64) not null,
    body varchar(4000) not null,
    sent_at timestamptz not null,
    read_at timestamptz,
    constraint uk_chat_message_number unique (conversation_id, message_number),
    constraint uk_chat_message_client_key unique (conversation_id, sender_person_id, client_key),
    constraint fk_chat_message_conversation foreign key (conversation_id) references chat_conversation (id),
    constraint fk_chat_message_sender foreign key (sender_person_id) references person (id),
    constraint ck_chat_message_number check (message_number >= 1),
    constraint ck_chat_message_body_not_blank check (length(btrim(body)) > 0),
    constraint ck_chat_message_client_key_not_blank check (length(btrim(client_key)) > 0)
);

create index idx_chat_message_sender on chat_message (sender_person_id);
create index idx_chat_message_unread on chat_message (conversation_id, sender_person_id) where read_at is null;

create table chat_setting (
    id smallint not null,
    students_can_start_conversations boolean not null,
    updated_at timestamptz not null,
    updated_by_id bigint references person (id),
    constraint pk_chat_setting primary key (id),
    constraint ck_chat_setting_singleton check (id = 1)
);

create index idx_chat_setting_updated_by on chat_setting (updated_by_id) where updated_by_id is not null;

insert into chat_setting (id, students_can_start_conversations, updated_at) values (1, true, now());

create table chat_conversation_review (
    id bigserial primary key,
    conversation_id bigint not null,
    reviewer_person_id bigint not null,
    reason varchar(500) not null,
    reviewed_at timestamptz not null,
    constraint fk_chat_conversation_review_conversation foreign key (conversation_id) references chat_conversation (id),
    constraint fk_chat_conversation_review_reviewer foreign key (reviewer_person_id) references person (id),
    constraint ck_chat_conversation_review_reason_not_blank check (length(btrim(reason)) >= 10)
);

create index idx_chat_conversation_review_conversation on chat_conversation_review (conversation_id, reviewed_at desc);
create index idx_chat_conversation_review_reviewer on chat_conversation_review (reviewer_person_id);
