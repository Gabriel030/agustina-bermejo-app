export function reportCatalog(overrides = {}) {
  return {
    categories: [
      {
        category: 'STUDENTS',
        label: 'Alumnos',
        reports: [
          { type: 'REGULAR_STUDENTS_NOT_ATTENDING', label: 'Alumnos regulares que no están cursando materias', available: false },
          { type: 'APPROVED_SUBJECTS', label: 'Materias aprobadas', available: false },
          { type: 'STATUS_MATRIX', label: 'Matriz de estados por materia', available: true },
          { type: 'STUDENT_ROSTER', label: 'Nómina de alumnos', available: false },
        ],
      },
      {
        category: 'STATISTICS',
        label: 'Estadísticas / Cantidades',
        reports: [
          { type: 'COUNT_BY_PROGRAM', label: 'Cantidad de alumnos por carrera', available: false },
          { type: 'COUNT_BY_NATIONALITY', label: 'Cantidad de alumnos por nacionalidad', available: false },
        ],
      },
      {
        category: 'ABSENCES',
        label: 'Inasistencias',
        reports: [{ type: 'ATTENDANCE_SHEET', label: 'Planilla de asistencia', available: false }],
      },
      {
        category: 'ACADEMIC_STANDING',
        label: 'Situación académica',
        reports: [
          { type: 'GRADUATES', label: 'Egresados', available: false },
          { type: 'AVERAGES', label: 'Promedios', available: false },
        ],
      },
    ],
    ...overrides,
  };
}
