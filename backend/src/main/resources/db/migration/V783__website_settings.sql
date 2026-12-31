create table website_settings (
    id                   smallint primary key,
    site_name            varchar(150) not null,
    tagline              varchar(300),
    platform_url         varchar(300) not null,
    show_prices          boolean      not null,
    few_places_threshold integer      not null,
    contact_email        varchar(150),
    contact_phone        varchar(60),
    whatsapp_number      varchar(20),
    address              varchar(300),
    office_hours         varchar(600),
    instagram_url        varchar(300),
    facebook_url         varchar(300),
    tiktok_url           varchar(300),
    youtube_url          varchar(300),
    x_url                varchar(300),
    constraint website_settings_single_row check (id = 1),
    constraint website_settings_threshold_range check (few_places_threshold between 0 and 1000)
);

insert into permission (code, module, description, fixed_to_director, sensitive) values
    ('website.edit', 'website', 'Editar los datos de la web propia', false, false);

insert into role_permission (role, permission_id)
select 'DIRECTOR', permission.id from permission where permission.code = 'website.edit';

insert into role_base_permission (role_id, permission_id)
select role.id, permission.id
from role_permission
join role on role.id = role_permission.role_id
join permission on permission.id = role_permission.permission_id
where permission.module = 'website';
