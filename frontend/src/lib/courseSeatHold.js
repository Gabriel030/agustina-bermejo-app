import { formatDate, formatDateTime } from '@/lib/billing';

export function isCourseSeatHeld(enrollment) {
  return enrollment?.status === 'WAITLISTED' && !!enrollment.paymentDueAt;
}

export function formatSeatHoldDeadline(paymentDueAt) {
  const [date, time] = formatDateTime(paymentDueAt).split(' ');
  return time ? `${date} a las ${time}` : formatDate(paymentDueAt);
}
