create table if not exists user_ui_state (
    person_id bigint not null references person (id) on delete cascade,
    key varchar(64) not null,
    value jsonb not null,
    updated_at timestamptz not null,
    primary key (person_id, key),
    constraint user_ui_state_key_format check (key ~ '^[a-z0-9.-]{1,64}$'),
    constraint user_ui_state_value_object check (jsonb_typeof(value) = 'object'),
    constraint user_ui_state_value_size check (octet_length(value::text) <= 8192)
);
