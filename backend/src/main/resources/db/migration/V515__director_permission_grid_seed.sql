alter table permission add column director_irrevocable boolean not null default false;

update permission set director_irrevocable = true
where code in (
    'billing.read_authorization_requests',
    'billing.read_billing_runs',
    'billing.read_late_payment_settings',
    'billing.read_prices',
    'billing.read_year_billing_templates',
    'billing.read_annual_upfront_terms_versions',
    'billing.read_discounts');

insert into role_permission (role, permission_id)
select 'DIRECTOR', permission.id
from permission
on conflict (role, permission_id) do nothing;
