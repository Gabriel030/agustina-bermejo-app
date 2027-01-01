alter table news_item_audience
    drop constraint news_item_audience_role_enum;

alter table news_item_audience
    alter column role type varchar(50);

alter table news_item_audience
    add constraint fk_news_item_audience_role foreign key (role) references role (name) on delete cascade;

create index idx_news_item_audience_role on news_item_audience (role);
