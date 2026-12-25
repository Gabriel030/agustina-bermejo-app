alter table exam_board_instructor add column role varchar(20) not null default 'MEMBER';

alter table exam_board_instructor add constraint exam_board_instructor_role_enum check (role in ('PRESIDENT', 'MEMBER'));

update exam_board_instructor
set role = 'PRESIDENT'
where id in (select min(id) from exam_board_instructor group by exam_board_id);

create unique index uk_ebi_board_president on exam_board_instructor (exam_board_id) where role = 'PRESIDENT';

alter table exam_board add column book_number varchar(40);
alter table exam_board add column folio_number varchar(40);

alter table exam_board_audit alter column actor_person_id drop not null;

alter table exam_board_audit drop constraint ck_exam_board_audit_action;
alter table exam_board_audit add constraint ck_exam_board_audit_action
    check (action in ('REOPENED', 'TRIBUNAL_MEMBER_REMOVED', 'TRIBUNAL_MEMBER_REPLACED', 'CAPACITY_CHANGED',
                      'TRIBUNAL_PRESIDENT_ASSIGNED', 'TRIBUNAL_PRESIDENT_REPLACED', 'TRIBUNAL_MEMBER_ADDED'));
