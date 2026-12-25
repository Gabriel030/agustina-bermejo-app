alter table course_subject_prerequisite drop constraint if exists course_subject_prerequisite_requirement_type_enum;
alter table course_subject_prerequisite
    add constraint course_subject_prerequisite_requirement_type_enum
    check (requirement_type in ('APPROVED', 'PASSED_COURSEWORK', 'NOT_REQUIRED'));

update program_subject_prerequisite
set min_grade = null
where requirement_type = 'PASSED_COURSEWORK' and min_grade is not null;

alter table program_subject_prerequisite
    add column if not exists exam_requirement_type varchar(30) not null default 'APPROVED',
    add column if not exists promotion_requirement_type varchar(30) not null default 'APPROVED';

alter table program_subject_prerequisite drop constraint if exists program_subject_prerequisite_requirement_type_enum;
alter table program_subject_prerequisite drop constraint if exists program_subject_prerequisite_exam_requirement_type_enum;
alter table program_subject_prerequisite drop constraint if exists program_subject_prerequisite_promotion_requirement_type_enum;
alter table program_subject_prerequisite drop constraint if exists ck_program_subject_prerequisite_promotion_not_below_course;
alter table program_subject_prerequisite
    add constraint program_subject_prerequisite_requirement_type_enum
    check (requirement_type in ('APPROVED', 'PASSED_COURSEWORK', 'NOT_REQUIRED')),
    add constraint program_subject_prerequisite_exam_requirement_type_enum
    check (exam_requirement_type in ('APPROVED', 'PASSED_COURSEWORK', 'NOT_REQUIRED')),
    add constraint program_subject_prerequisite_promotion_requirement_type_enum
    check (promotion_requirement_type in ('APPROVED', 'PASSED_COURSEWORK', 'NOT_REQUIRED')),
    add constraint ck_program_subject_prerequisite_promotion_not_below_course
    check (case promotion_requirement_type when 'APPROVED' then 2 when 'PASSED_COURSEWORK' then 1 else 0 end
        >= case requirement_type when 'APPROVED' then 2 when 'PASSED_COURSEWORK' then 1 else 0 end);

alter table program_subject_prerequisite_history
    add column if not exists exam_requirement_type varchar(30),
    add column if not exists promotion_requirement_type varchar(30);

update program_subject_prerequisite_history
set exam_requirement_type = 'APPROVED', promotion_requirement_type = 'APPROVED'
where relation_kind = 'PREREQUISITE' and exam_requirement_type is null;

alter table program_subject_prerequisite_history drop constraint if exists program_subject_prerequisite_history_requirement_type_enum;
alter table program_subject_prerequisite_history drop constraint if exists program_subject_prerequisite_history_exam_requirement_type_enum;
alter table program_subject_prerequisite_history drop constraint if exists psp_history_promotion_requirement_type_enum;
alter table program_subject_prerequisite_history drop constraint if exists program_subject_prerequisite_history_action_enum;
alter table program_subject_prerequisite_history drop constraint if exists program_subject_prerequisite_history_requirement_by_kind;
alter table program_subject_prerequisite_history
    add constraint program_subject_prerequisite_history_requirement_type_enum
    check (requirement_type in ('APPROVED', 'PASSED_COURSEWORK', 'NOT_REQUIRED')),
    add constraint program_subject_prerequisite_history_exam_requirement_type_enum
    check (exam_requirement_type in ('APPROVED', 'PASSED_COURSEWORK', 'NOT_REQUIRED')),
    add constraint psp_history_promotion_requirement_type_enum
    check (promotion_requirement_type in ('APPROVED', 'PASSED_COURSEWORK', 'NOT_REQUIRED')),
    add constraint program_subject_prerequisite_history_action_enum
    check (action in ('CREATED', 'REMOVED', 'UPDATED')),
    add constraint program_subject_prerequisite_history_requirement_by_kind check (
        (relation_kind = 'PREREQUISITE' and requirement_type is not null
            and exam_requirement_type is not null and promotion_requirement_type is not null)
        or (relation_kind = 'COREQUISITE' and requirement_type is null
            and exam_requirement_type is null and promotion_requirement_type is null));
