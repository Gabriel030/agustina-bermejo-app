const REPORT_SCREEN_SLUGS = {
  STATUS_MATRIX: 'matriz-de-estados',
  STUDENT_ROSTER: 'nomina-de-alumnos',
  REGULAR_STUDENTS_NOT_ATTENDING: 'regulares-sin-cursar',
};

export function reportScreenSlugOf(type) {
  return REPORT_SCREEN_SLUGS[type] ?? null;
}
