alter table course_enrollment add column seat_held_until timestamp;

create index idx_course_enrollment_seat_held_until on course_enrollment (seat_held_until) where seat_held_until is not null;
