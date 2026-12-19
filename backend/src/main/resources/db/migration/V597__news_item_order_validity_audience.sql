alter table news_item
    add column display_order integer,
    add column visible_from date,
    add column visible_until date;

update news_item
set display_order = ranked.position
from (select id, row_number() over (order by created_at desc, id desc) as position from news_item) as ranked
where news_item.id = ranked.id;

alter table news_item
    alter column display_order set not null,
    add constraint ck_news_item_visibility_range check (visible_from is null or visible_until is null or visible_until >= visible_from);

create index ix_news_item_display_order on news_item (display_order, id);

create table news_item_audience (
    news_item_id bigint not null references news_item (id) on delete cascade,
    role varchar(20) not null,
    primary key (news_item_id, role),
    constraint news_item_audience_role_enum check (role in ('ALUMNO', 'DOCENTE', 'PRECEPTOR'))
);

insert into news_item_audience (news_item_id, role)
select id, 'ALUMNO' from news_item;
