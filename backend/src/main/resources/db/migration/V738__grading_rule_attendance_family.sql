alter table grading_rule_set drop constraint grading_rule_set_family_enum;
alter table grading_rule_set add constraint grading_rule_set_family_enum check (family in ('GRADES', 'ATTENDANCE'));

alter table grading_rule drop constraint grading_rule_result_enum;
alter table grading_rule add constraint grading_rule_result_enum check (result in (
    'PROMOTES', 'GOES_TO_FINAL', 'FAILED', 'IN_PROGRESS', 'REGULAR', 'REGULAR_NO_PROMOTION', 'REINCORPORATES', 'RETAKES', 'FREE'));
alter table grading_rule alter column result type varchar(30);

alter table grading_rule_condition drop constraint grading_rule_condition_instance_kind_enum;
alter table grading_rule_condition add constraint grading_rule_condition_instance_kind_enum check (instance_kind in (
    'EXAM', 'COURSEWORK', 'EXAMS_AVERAGE', 'TOTAL_AVERAGE', 'ABSENCE_TOTAL'));
alter table grading_rule_condition alter column instance_kind type varchar(30);

alter table grading_rule_final_grade_instance drop constraint grading_rule_final_grade_instance_instance_kind_enum;
alter table grading_rule_final_grade_instance add constraint grading_rule_final_grade_instance_instance_kind_enum check (instance_kind in (
    'EXAM', 'COURSEWORK', 'EXAMS_AVERAGE', 'TOTAL_AVERAGE', 'ABSENCE_TOTAL'));
alter table grading_rule_final_grade_instance alter column instance_kind type varchar(30);

alter table grading_rule_condition add column percent_threshold numeric(7, 6);
alter table grading_rule_condition alter column threshold drop not null;
alter table grading_rule_condition drop constraint ck_grading_rule_condition_threshold;
alter table grading_rule_condition add constraint ck_grading_rule_condition_threshold check (
    (instance_kind = 'ABSENCE_TOTAL' and threshold is null and percent_threshold between 0 and 1)
    or (instance_kind <> 'ABSENCE_TOTAL' and percent_threshold is null and threshold between 1 and 10));
