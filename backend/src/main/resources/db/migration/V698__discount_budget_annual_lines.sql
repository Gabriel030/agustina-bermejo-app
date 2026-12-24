create temporary table discount_budget_line_mapping (category varchar(30) primary key, budget_line varchar(30) not null) on commit drop;
insert into discount_budget_line_mapping (category, budget_line) values
    ('SCHOLARSHIP_INSTALLMENTS', 'SCHOLARSHIPS'),
    ('ENROLLMENT_FEE', 'CAMPAIGNS'),
    ('COURSE', 'CAMPAIGNS'),
    ('RETENTION', 'INDIVIDUAL_OFFERS'),
    ('FULL_PAYMENT', 'INDIVIDUAL_OFFERS');

alter table discount_budget add column budget_line varchar(30);
update discount_budget b set budget_line = m.budget_line from discount_budget_line_mapping m where m.category = b.category;

do $$
begin
    if exists (
        select 1 from discount_budget
        group by budget_line, period_year
        having count(distinct currency) > 1
    ) then
        raise exception 'discount_budget: una partida y año reúne topes en monedas distintas; unificar la moneda antes de migrar';
    end if;
end $$;

create temporary table discount_budget_survivor on commit drop as
select budget_line, period_year, min(id) as survivor_id, sum(limit_amount) as limit_total
from discount_budget
group by budget_line, period_year;

update discount_budget_entry e set budget_id = s.survivor_id
from discount_budget b
join discount_budget_survivor s on s.budget_line = b.budget_line and s.period_year = b.period_year
where e.budget_id = b.id and b.id <> s.survivor_id;

update discount_offer o set budget_id = s.survivor_id
from discount_budget b
join discount_budget_survivor s on s.budget_line = b.budget_line and s.period_year = b.period_year
where o.budget_id = b.id and b.id <> s.survivor_id;

delete from discount_budget b
using discount_budget_survivor s
where s.budget_line = b.budget_line and s.period_year = b.period_year and b.id <> s.survivor_id;

update discount_budget b set
    limit_amount = s.limit_total,
    period_start = make_date(b.period_year, 1, 1),
    period_end = make_date(b.period_year, 12, 31),
    version = b.version + 1,
    updated_at = now()
from discount_budget_survivor s
where s.survivor_id = b.id;

drop index ix_discount_budget_period;
alter table discount_budget drop constraint uq_discount_budget_category_period;
alter table discount_budget drop constraint discount_budget_category_enum;
alter table discount_budget drop constraint discount_budget_quarter_range;
alter table discount_budget drop column category;
alter table discount_budget drop column period_quarter;
alter table discount_budget alter column budget_line set not null;
alter table discount_budget add constraint discount_budget_budget_line_enum check (budget_line in ('SCHOLARSHIPS', 'CAMPAIGNS', 'INDIVIDUAL_OFFERS'));
alter table discount_budget add constraint uq_discount_budget_line_year unique (budget_line, period_year);
create index ix_discount_budget_period on discount_budget (period_year desc, id desc);

alter table discount_offer add column budget_line varchar(30);
update discount_offer o set budget_line = m.budget_line from discount_budget_line_mapping m where m.category = o.category;
alter table discount_offer alter column budget_line set not null;
alter table discount_offer add constraint discount_offer_budget_line_enum check (budget_line in ('SCHOLARSHIPS', 'CAMPAIGNS', 'INDIVIDUAL_OFFERS'));
