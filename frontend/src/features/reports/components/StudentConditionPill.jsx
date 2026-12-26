import { StatusPill } from '@/components/StatusPill';
import { STUDENT_CONDITION_PILLS } from '@/features/reports/lib/studentRoster';

export function StudentConditionPill({ condition }) {
  const pill = STUDENT_CONDITION_PILLS[condition];
  return <StatusPill tone={pill.tone}>{pill.label}</StatusPill>;
}
