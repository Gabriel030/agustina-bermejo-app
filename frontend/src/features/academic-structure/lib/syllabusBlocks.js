const FORMATION_BLOCK = {
  key: 'formation',
  type: 'formation',
  label: 'Agrupador de formación',
  help: 'Campo de formación o trayecto que fija la resolución, y su orden.',
};

const HOURS_BLOCK = {
  key: 'hours',
  type: 'hours',
  label: 'Carga horaria de la resolución',
  help: 'Horas reloj y módulos por semana que fija la resolución. Es informativo: las horas operativas siguen en la materia.',
};

const INTRODUCTION_BLOCK = {
  key: 'introduction',
  type: 'text',
  label: 'Síntesis introductoria',
  help: 'Los «alcances» o la «síntesis introductoria» de la resolución.',
};

const OUTCOMES_BLOCK = {
  key: 'learningOutcomes',
  type: 'outcomes',
  label: 'Resultados de aprendizaje',
  help: 'Expectativas de logro o capacidades profesionales. Usá las flechas para reordenar.',
};

const UNITS_BLOCK = {
  key: 'units',
  type: 'units',
  label: 'Unidades',
  help: 'Cada unidad lleva su título y el contenido completo. Los temas son opcionales.',
};

const PRACTICE_BLOCK = {
  key: 'professionalPractice',
  type: 'text',
  label: 'Prácticas profesionalizantes',
  help: 'Prácticas en entornos formativos (opcional).',
};

const EVALUATION_BLOCK = {
  key: 'evaluationReferences',
  type: 'text',
  label: 'Referenciales de evaluación',
  help: 'Criterios e instrumentos de evaluación (opcional).',
};

const ENVIRONMENT_BLOCK = {
  key: 'learningEnvironment',
  type: 'text',
  label: 'Entorno de aprendizaje',
  help: 'Espacios y recursos que requiere la cursada (opcional).',
};

const PROFILE_BLOCK = {
  key: 'teachingProfile',
  type: 'text',
  label: 'Perfil docente',
  help: 'Formación y experiencia que se espera de quien dicta (opcional).',
};

const BIBLIOGRAPHY_BASIC_BLOCK = {
  key: 'bibliographyBasic',
  type: 'text',
  label: 'Bibliografía básica',
  help: 'Una referencia por renglón.',
};

const BIBLIOGRAPHY_COMPLEMENTARY_BLOCK = {
  key: 'bibliographyComplementary',
  type: 'text',
  label: 'Bibliografía complementaria',
  help: 'Una referencia por renglón.',
};

const SUBJECT_BLOCKS = [
  FORMATION_BLOCK,
  HOURS_BLOCK,
  INTRODUCTION_BLOCK,
  OUTCOMES_BLOCK,
  UNITS_BLOCK,
  PRACTICE_BLOCK,
  EVALUATION_BLOCK,
  ENVIRONMENT_BLOCK,
  PROFILE_BLOCK,
  BIBLIOGRAPHY_BASIC_BLOCK,
  BIBLIOGRAPHY_COMPLEMENTARY_BLOCK,
];

const COURSE_PRIMARY_BLOCKS = [
  INTRODUCTION_BLOCK,
  OUTCOMES_BLOCK,
  UNITS_BLOCK,
  EVALUATION_BLOCK,
  BIBLIOGRAPHY_BASIC_BLOCK,
  BIBLIOGRAPHY_COMPLEMENTARY_BLOCK,
];

const COURSE_SECONDARY_BLOCKS = [
  FORMATION_BLOCK,
  HOURS_BLOCK,
  PRACTICE_BLOCK,
  ENVIRONMENT_BLOCK,
  PROFILE_BLOCK,
];

export function syllabusBlocksFor(fieldsProfile) {
  if (fieldsProfile === 'full') return { primary: SUBJECT_BLOCKS, secondary: [] };
  return { primary: COURSE_PRIMARY_BLOCKS, secondary: COURSE_SECONDARY_BLOCKS };
}

export function isSyllabusBlockEmpty(block, values) {
  switch (block.type) {
    case 'formation':
      return values.formationGroup.trim().length === 0;
    case 'hours':
      return values.resolutionHours === '' && values.weeklyModules === '';
    case 'outcomes':
      return values.learningOutcomes.length === 0;
    case 'units':
      return values.units.length === 0;
    default:
      return values[block.key].trim().length === 0;
  }
}

export function countPendingSecondaryBlocks(values) {
  return COURSE_SECONDARY_BLOCKS.filter((block) => isSyllabusBlockEmpty(block, values)).length;
}
