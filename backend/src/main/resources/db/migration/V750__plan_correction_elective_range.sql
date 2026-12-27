alter table plan_structure_correction drop constraint ck_plan_structure_correction_type;
alter table plan_structure_correction add constraint ck_plan_structure_correction_type check (correction_type in ('REMOVE_PREREQUISITE', 'ADD_PREREQUISITE', 'REMOVE_COREQUISITE', 'ADD_COREQUISITE', 'UPDATE_SUBJECT', 'ADD_SUBJECT', 'DEACTIVATE_SUBJECT', 'UPDATE_ELECTIVE_RANGE'));
