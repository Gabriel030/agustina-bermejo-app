export function uncoveredTarget(extra = {}) {
  return {
    kind: 'SUBJECT_SECTION',
    targetId: 1,
    name: 'Taller de Proyectos · 3º A',
    context: 'Carrera · turno mañana',
    status: 'WITHOUT_ACTIVE_PRECEPTOR',
    studentCount: 0,
    previousHolders: [{ personId: 41, personName: 'Hernán Vidal' }],
    ...extra,
  };
}

export const UNCOVERED_TARGETS = [
  uncoveredTarget({ targetId: 1, name: 'Taller de Proyectos · 3º A', context: 'Carrera · turno mañana', previousHolders: [{ personId: 41, personName: 'Hernán Vidal' }] }),
  uncoveredTarget({ kind: 'COURSE_SECTION', targetId: 2, name: 'Inglés Técnico · Curso A', context: 'Curso · lunes y jueves', previousHolders: [{ personId: 42, personName: 'Mario Pereyra' }] }),
  uncoveredTarget({ kind: 'COURSE_SECTION', targetId: 3, name: 'Redacción · Curso B', context: 'Curso · martes', previousHolders: [{ personId: 42, personName: 'Mario Pereyra' }] }),
  uncoveredTarget({ kind: 'PROGRAM_COHORT', targetId: 4, name: 'Cohorte 2026 · Tec. en Diseño', context: 'Cohorte · responsable', previousHolders: [{ personId: 43, personName: 'Sofía Díaz' }] }),
  uncoveredTarget({ targetId: 5, name: 'Matemática Aplicada · 1º B', context: 'Carrera · turno tarde', previousHolders: [{ personId: 44, personName: 'Gonzalo Iriarte' }] }),
  uncoveredTarget({ kind: 'COURSE', targetId: 6, name: 'Introducción a la Edición', context: 'Curso · sin comisiones', previousHolders: [] }),
  uncoveredTarget({ targetId: 7, name: 'Diseño Editorial · 2º A', context: 'Carrera · turno noche', previousHolders: [{ personId: 45, personName: 'Lorena Gil' }] }),
  uncoveredTarget({ targetId: 8, name: 'Historia del Arte · 1º A', context: 'Carrera · turno mañana', previousHolders: [{ personId: 46, personName: 'Ramiro Ortega' }] }),
  uncoveredTarget({ kind: 'COURSE_SECTION', targetId: 9, name: 'Fotografía Básica · Curso C', context: 'Curso · viernes', previousHolders: [{ personId: 47, personName: 'Valeria Soto' }] }),
  uncoveredTarget({
    targetId: 10,
    name: 'Práctica Profesional · 3º B',
    context: 'Carrera · turno tarde',
    status: 'WITH_ACTIVE_REPLACEMENT',
    previousHolders: [{ personId: 48, personName: 'Diego Medina' }],
  }),
  uncoveredTarget({
    kind: 'PROGRAM_COHORT',
    targetId: 11,
    name: 'Cohorte 2026 · Gestión Cultural',
    context: 'Cohorte · responsable',
    status: 'WITH_ACTIVE_REPLACEMENT',
    previousHolders: [{ personId: 49, personName: 'Carla Benítez' }],
  }),
];

export function uncoveredPage(items, { page = 0, size = 20 } = {}) {
  const start = page * size;
  return { items: items.slice(start, start + size), page, size, totalElements: items.length };
}
