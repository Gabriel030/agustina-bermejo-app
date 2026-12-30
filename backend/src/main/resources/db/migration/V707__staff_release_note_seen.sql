create table staff_release_note_seen (
    person_id bigint not null,
    role varchar(30) not null,
    last_seen_release integer not null,
    updated_at timestamptz not null,
    primary key (person_id, role),
    constraint fk_staff_release_note_seen_person foreign key (person_id) references person (id),
    constraint ck_staff_release_note_seen_release_positive check (last_seen_release > 0)
);
