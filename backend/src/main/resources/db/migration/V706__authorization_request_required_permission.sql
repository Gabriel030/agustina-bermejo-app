alter table authorization_request drop constraint authorization_request_required_role_enum;

alter table authorization_request rename column required_role to required_permission;

alter table authorization_request alter column required_permission type varchar(80);

update authorization_request set required_permission = 'billing.decide_authorization_request';

alter table authorization_request
    add constraint authorization_request_required_permission_enum check (required_permission in ('billing.decide_authorization_request'));
