alter table person add column created_at timestamp(6);

update person p
set created_at = least_of.first_seen
from (
    select person_id, min(seen_at) as first_seen
    from (
        select person_id, created_at as seen_at from refresh_token
        union all
        select person_id, created_at as seen_at from activation_token
        union all
        select entity_id as person_id, occurred_at as seen_at from audit_log
        where action = 'STAFF_CREATED' and entity_type = 'PERSON'
    ) sources
    group by person_id
) least_of
where p.id = least_of.person_id;

alter table person alter column created_at set default now();
