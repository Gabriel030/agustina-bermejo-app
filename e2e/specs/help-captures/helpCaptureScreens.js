import { expect } from '@playwright/test';
import {
  CAREER_ENROLLMENTS,
  CAREER_PROGRESS,
  CURRICULUM_PROGRESS,
  FIRST_DIRECTOR_STATUS,
  GRADUATION_PROJECTION,
  GRADE_ITEMS,
  PENDING_APPLICATIONS,
  ROSTER,
  SECTION_ENROLLMENTS,
  SETTINGS,
  TEACHING_SECTIONS,
  CLOSURE_LIST,
  CLOSURE_LIST_TERMS,
} from '../visual/pilotsData.js';

const FICTIONAL_INSTITUTE = 'Instituto Ejemplo';

const STUDENT_OVERRIDES = {
  '/me/program-enrollments': CAREER_ENROLLMENTS,
  '/me/program-enrollments/41/progress': CAREER_PROGRESS,
  '/me/program-enrollments/41/progress/subjects': CURRICULUM_PROGRESS,
  '/me/program-enrollments/41/progress/projection': GRADUATION_PROJECTION,
  '/me/section-enrollments': SECTION_ENROLLMENTS,
  '/me/section-enrollments/301/grade-items': GRADE_ITEMS,
};

const TEACHING_OVERRIDES = {
  '/me/teaching-sections': TEACHING_SECTIONS,
  '/program-sections/5/roster': ROSTER,
  '/program-sections/5/attendance/history': { classDates: [], rows: [] },
  '/program-sections/5/class-sessions/2026-11-25': null,
};

export const HELP_CAPTURES = [
  {
    slug: 'iniciar-sesion',
    task: 'first-day/sign-in-and-activate',
    path: '/login',
    ready: (page) => expect(page.getByRole('button', { name: 'Ingresar' })).toBeVisible(),
  },
  {
    slug: 'olvide-mi-contrasena',
    task: 'first-day/recover-password',
    path: '/olvide-mi-contrasena',
    ready: (page) => expect(page.getByRole('main')).toBeVisible(),
  },
  {
    slug: 'alumno-mis-carreras',
    task: 'students/student-courses-and-careers',
    path: '/alumno/mis-carreras?carrera=41&tab=materias',
    roles: ['ALUMNO'],
    overrides: STUDENT_OVERRIDES,
    ready: (page) => expect(page.getByText('Enfermería Básica').first()).toBeVisible(),
  },
  {
    slug: 'solicitudes-de-ingreso',
    task: 'students/enrollment-applications',
    path: '/administrativo/solicitudes-de-ingreso',
    roles: ['ADMINISTRATIVO'],
    overrides: { '/program-enrollment-applications/pending': PENDING_APPLICATIONS },
    ready: (page) => expect(page.getByText('Mateo Fernández').first()).toBeVisible(),
  },
  {
    slug: 'tomar-asistencia',
    task: 'students/take-attendance',
    path: '/docente/tomar-asistencia?seccion=PROGRAM-5',
    roles: ['DOCENTE'],
    overrides: TEACHING_OVERRIDES,
    ready: (page) => expect(page.getByText('Ana Gómez')).toBeVisible(),
  },
  {
    slug: 'cierres-de-comision',
    task: 'monthly-and-yearly/close-section',
    path: '/director/cierres-de-comision',
    roles: ['DIRECTOR'],
    overrides: { '/commission-closures': CLOSURE_LIST, '/terms': CLOSURE_LIST_TERMS },
    ready: (page) => expect(page.getByText('Teorías Socioculturales').first()).toBeVisible(),
  },
  {
    slug: 'ajustes-del-instituto',
    task: 'institution/institution-settings',
    path: '/director/ajustes-del-instituto',
    roles: ['DIRECTOR'],
    overrides: { '/institution/academic-settings': SETTINGS },
    ready: (page) => expect(page.getByRole('heading', { name: /Ajustes del instituto/ })).toBeVisible(),
  },
  {
    slug: 'primer-director',
    task: 'institution/first-director',
    path: '/platform_admin/primer-director',
    roles: ['PLATFORM_ADMIN'],
    overrides: {
      '/platform/provisioning/first-director/status': { ...FIRST_DIRECTOR_STATUS, institutionName: FICTIONAL_INSTITUTE },
    },
    ready: (page) => expect(page.getByRole('main')).toBeVisible(),
  },
];
