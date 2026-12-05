import { z } from 'zod';
import { isFutureSchedule, toDateField, toScheduledAt, toTimeField } from '@/features/informative-sessions/lib/sessionSchedule';

export const SESSION_TITLE_MAX = 200;
export const MODALITY_LABELS = { ONLINE: 'Online', IN_PERSON: 'Presencial' };

const TIME_PATTERN = /^([01]\d|2[0-3]):[0-5]\d$/;
const SECURE_URL_PATTERN = /^https?:\/\/\S+$/i;

export const EMPTY_SESSION_VALUES = {
  title: '',
  date: '',
  time: '',
  modality: 'ONLINE',
  place: '',
  programId: '',
  capacity: '',
};

export function toFormValues(session) {
  if (!session) return EMPTY_SESSION_VALUES;
  return {
    title: session.title,
    date: toDateField(session.scheduledAt),
    time: toTimeField(session.scheduledAt),
    modality: session.modality,
    place: (session.modality === 'ONLINE' ? session.meetingUrl : session.location) ?? '',
    programId: session.relatedProgramId == null ? '' : String(session.relatedProgramId),
    capacity: session.capacity == null ? '' : String(session.capacity),
  };
}

export function buildSessionSchema({ registrations = 0, now = () => Date.now() } = {}) {
  return z
    .object({
      title: z.string().trim().min(1, 'Escribí un título.').max(SESSION_TITLE_MAX, `Máximo ${SESSION_TITLE_MAX} caracteres.`),
      date: z.string().min(1, 'Elegí una fecha.'),
      time: z.string().trim().regex(TIME_PATTERN, 'Usá el formato HH:MM.'),
      modality: z.enum(['ONLINE', 'IN_PERSON']),
      place: z.string().trim().max(500, 'Máximo 500 caracteres.'),
      programId: z.string(),
      capacity: z.string().trim(),
    })
    .superRefine((values, context) => {
      if (values.date && TIME_PATTERN.test(values.time) && !isFutureSchedule(values.date, values.time, now())) {
        context.addIssue({ code: 'custom', path: ['date'], message: 'Elegí una fecha futura.' });
      }
      if (values.modality === 'ONLINE' && values.place && !SECURE_URL_PATTERN.test(values.place)) {
        context.addIssue({ code: 'custom', path: ['place'], message: 'Usá un enlace que empiece con https://.' });
      }
      if (values.capacity !== '') {
        const capacity = Number(values.capacity);
        if (!Number.isInteger(capacity) || capacity < 1) {
          context.addIssue({ code: 'custom', path: ['capacity'], message: 'Ingresá un número entero desde 1.' });
        } else if (capacity < registrations) {
          context.addIssue({ code: 'custom', path: ['capacity'], message: `No puede ser menor a las ${registrations} reservas.` });
        }
      }
    });
}

export function toSessionPayload(values) {
  const online = values.modality === 'ONLINE';
  const place = values.place.trim();
  return {
    title: values.title.trim(),
    scheduledAt: toScheduledAt(values.date, values.time.trim()),
    modality: values.modality,
    meetingUrl: online && place ? place : null,
    location: !online && place ? place : null,
    capacity: values.capacity === '' ? null : Number(values.capacity),
    relatedProgramId: values.programId === '' ? null : Number(values.programId),
  };
}

export function sessionFormChanged(values, initial) {
  return values.date !== initial.date || values.time !== initial.time || values.modality !== initial.modality;
}
