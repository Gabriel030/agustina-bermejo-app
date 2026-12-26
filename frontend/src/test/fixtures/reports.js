export function reportCatalog(overrides = {}) {
  return {
    categories: [
      {
        category: 'STUDENTS',
        label: 'Alumnos',
        reports: [
          { type: 'REGULAR_STUDENTS_NOT_ATTENDING', label: 'Alumnos regulares que no están cursando materias', available: true },
          { type: 'APPROVED_SUBJECTS', label: 'Materias aprobadas', available: false },
          { type: 'STATUS_MATRIX', label: 'Matriz de estados por materia', available: true },
          { type: 'STUDENT_ROSTER', label: 'Nómina de alumnos', available: true },
        ],
      },
      {
        category: 'STATISTICS',
        label: 'Estadísticas',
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

export function statusMatrix(overrides = {}) {
  const subjects = [
    { subjectId: 1, name: 'Programación I', curricularYear: 1, elective: false },
    { subjectId: 2, name: 'Matemática', curricularYear: 1, elective: false },
    { subjectId: 3, name: 'Base de datos', curricularYear: 2, elective: false },
  ];
  const items = [
    { enrollmentId: 101, studentId: 1, lastname: 'Acosta', name: 'Lucía', documentNumber: '27456121', cohortCode: '2024-A', entryYear: 2024, cells: ['REQUIRES_FINAL', 'APPROVED', 'IN_PROGRESS'], approvedCount: 1 },
    { enrollmentId: 102, studentId: 2, lastname: 'Benítez', name: 'Martín', documentNumber: '31882904', cohortCode: '2024-A', entryYear: 2024, cells: ['APPROVED', 'REQUIRES_FINAL', 'RETAKE'], approvedCount: 1 },
    { enrollmentId: 103, studentId: 3, lastname: 'Cabrera', name: 'Sofía', documentNumber: '35120377', cohortCode: '2025-B', entryYear: 2025, cells: ['NOT_TAKEN', 'APPROVAL_PENDING', 'APPROVED'], approvedCount: 1 },
  ];
  return { subjects, items, page: 0, size: 25, totalElements: items.length, ...overrides };
}

export function studentRoster(overrides = {}) {
  const items = [
    { enrollmentId: 201, studentId: 11, lastname: 'Acosta', name: 'Lucía', documentNumber: '27456121', cohortCode: '2024-A', entryYear: 2024, condition: 'REGULAR', activeSubjectCount: 2 },
    { enrollmentId: 202, studentId: 12, lastname: 'Benítez', name: 'Martín', documentNumber: '31882904', cohortCode: '2024-A', entryYear: 2024, condition: 'NOT_REGULAR', activeSubjectCount: 1 },
    { enrollmentId: 203, studentId: 13, lastname: 'Cabrera', name: 'Sofía', documentNumber: '35120377', cohortCode: '2025-B', entryYear: 2025, condition: 'REGULAR', activeSubjectCount: 0 },
  ];
  return { items, page: 0, size: 50, totalElements: items.length, ...overrides };
}

export function regularNotAttending(overrides = {}) {
  const items = [
    { enrollmentId: 301, studentId: 21, lastname: 'Figueroa', name: 'Ana', documentNumber: '29110452', cohortCode: '2023-A', entryYear: 2023 },
    { enrollmentId: 302, studentId: 22, lastname: 'Giménez', name: 'Javier', documentNumber: '33740918', cohortCode: '2024-B', entryYear: 2024 },
  ];
  return { items, page: 0, size: 50, totalElements: items.length, ...overrides };
}

export function reportSignatories(overrides = {}) {
  return {
    reportType: 'STATUS_MATRIX',
    configured: false,
    signers: [
      { id: 1, name: 'María Quiroga', role: 'Representante legal', hasSignature: true },
      { id: 2, name: 'Pablo Ledesma', role: 'Director', hasSignature: false },
    ],
    candidates: [
      { id: 1, name: 'María Quiroga', role: 'Representante legal', hasSignature: true },
      { id: 2, name: 'Pablo Ledesma', role: 'Director', hasSignature: false },
      { id: 3, name: 'Julia Sosa', role: 'Subdirectora', hasSignature: true },
    ],
    ...overrides,
  };
}
