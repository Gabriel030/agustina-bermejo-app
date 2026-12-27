alter table exam_board add column capacity integer;
alter table exam_board add constraint ck_exam_board_capacity_positive check (capacity is null or capacity > 0);

alter table exam_board_audit add column detail varchar(500);
alter table exam_board_audit drop constraint ck_exam_board_audit_action;
alter table exam_board_audit add constraint ck_exam_board_audit_action
    check (action in ('REOPENED', 'TRIBUNAL_MEMBER_REMOVED', 'TRIBUNAL_MEMBER_REPLACED', 'CAPACITY_CHANGED'));
