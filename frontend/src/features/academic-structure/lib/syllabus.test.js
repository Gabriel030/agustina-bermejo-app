import { describe, expect, it } from 'vitest';
import {
  emptySyllabusValues,
  splitLines,
  syllabusCandidates,
  syllabusChanges,
  syllabusDraftRequest,
  syllabusFilterCandidates,
  syllabusOwner,
  syllabusValuesFromVersion,
  syllabusVersionRows,
  unitsWithoutTitleCount,
} from './syllabus';

const publishedVersion = {
  id: 7,
  number: 2,
  status: 'PUBLISHED',
  publishedAt: '2026-12-01T10:00:00Z',
  updatedAt: '2026-12-01T10:00:00Z',
  formationGroup: 'Formación específica',
  formationOrder: 3,
  introduction: 'Introduce la anatomía.',
  learningOutcomes: ['Identifica estructuras', 'Describe procesos'],
  units: [{ title: 'Unidad 1', content: 'Contenido general', topics: ['Huesos', 'Músculos'] }],
  references: [
    { kind: 'BASIC', text: 'Gray, Anatomía' },
    { kind: 'COMPLEMENTARY', text: 'Atlas de bolsillo' },
  ],
  evaluationReferences: 'Examen escrito',
  professionalPractice: null,
  learningEnvironment: null,
  teachingProfile: null,
  resolutionHours: 128,
  weeklyModules: 4,
};

describe('syllabus form mapping', () => {
  it('given a published version, when mapped to form values, then lines and references become editable text', () => {
    const values = syllabusValuesFromVersion(publishedVersion);

    expect(values.learningOutcomes).toEqual([{ text: 'Identifica estructuras' }, { text: 'Describe procesos' }]);
    expect(values.bibliographyBasic).toBe('Gray, Anatomía');
    expect(values.bibliographyComplementary).toBe('Atlas de bolsillo');
    expect(values.units).toEqual([{ title: 'Unidad 1', content: 'Contenido general', topics: 'Huesos\nMúsculos' }]);
    expect(values.resolutionHours).toBe('128');
  });

  it('given no version, when mapped to form values, then the form starts empty', () => {
    expect(syllabusValuesFromVersion(null)).toEqual(emptySyllabusValues());
  });

  it('given form values with blank lines and spaces, when built into a draft request, then the request trims them and keeps the contract shape', () => {
    const values = {
      ...emptySyllabusValues(),
      formationGroup: '  Campo general  ',
      learningOutcomes: [{ text: ' Primera ' }, { text: '' }, { text: '  Segunda  ' }],
      bibliographyBasic: 'Libro A\n',
      bibliographyComplementary: '',
      units: [{ title: ' Unidad 1 ', content: ' Texto ', topics: 'Tema A\n\nTema B' }],
      resolutionHours: '',
      weeklyModules: '4',
    };

    const request = syllabusDraftRequest(values);

    expect(request.formationGroup).toBe('Campo general');
    expect(request.learningOutcomes).toEqual(['Primera', 'Segunda']);
    expect(request.references).toEqual([{ kind: 'BASIC', text: 'Libro A' }]);
    expect(request.units).toEqual([{ title: 'Unidad 1', content: 'Texto', topics: ['Tema A', 'Tema B'] }]);
    expect(request.resolutionHours).toBe(0);
    expect(request.weeklyModules).toBe(4);
    expect(request.formationOrder).toBe(0);
  });
});

describe('syllabus helpers', () => {
  it('given units with and without title, when counted, then only the blank titles are reported', () => {
    const units = [
      { title: 'Unidad 1', content: '', topics: '' },
      { title: '   ', content: '', topics: '' },
      { title: '', content: '', topics: '' },
    ];

    expect(unitsWithoutTitleCount(units)).toBe(2);
  });

  it('given text with empty lines, when split, then only the non blank lines remain', () => {
    expect(splitLines('a\n\n b \n')).toEqual(['a', 'b']);
  });

  it('given sources with and without program, when building candidates, then the owner and programless sources are left out', () => {
    const owner = syllabusOwner('subject', 10);
    const sources = [
      { id: 10, name: 'Anatomía', syllabus: publishedVersion },
      { id: 11, name: 'Fisiología', syllabus: null, context: 'Enfermería' },
      { id: 12, name: 'Bioquímica', syllabus: publishedVersion, context: 'Enfermería' },
    ];

    expect(syllabusCandidates(owner, sources)).toEqual([{ id: 12, name: 'Bioquímica', context: 'Enfermería' }]);
  });

  it('given candidates, when filtered by name or context, then the matching ones remain', () => {
    const candidates = [
      { id: 1, name: 'Anatomía', context: 'Enfermería' },
      { id: 2, name: 'Química', context: 'Radiología' },
    ];

    expect(syllabusFilterCandidates(candidates, 'radio')).toEqual([{ id: 2, name: 'Química', context: 'Radiología' }]);
    expect(syllabusFilterCandidates(candidates, '  ')).toHaveLength(2);
  });
});

describe('syllabus changes for the publish confirmation', () => {
  it('given a draft with an added unit and a new outcome, when compared with the current version, then the summary lists them', () => {
    const current = syllabusValuesFromVersion(publishedVersion);
    const draft = {
      ...current,
      learningOutcomes: [...current.learningOutcomes, { text: 'Nuevo resultado' }],
      units: [...current.units, { title: 'Unidad 2', content: '', topics: '' }],
    };

    expect(syllabusChanges(current, draft)).toEqual([
      'Unidades: 1 agregada, 0 quitadas, 0 editadas.',
      'Resultados de aprendizaje: 1 agregado.',
    ]);
  });

  it('given no current version, when compared with a draft, then every unit counts as added', () => {
    const draft = { ...emptySyllabusValues(), units: [{ title: 'Unidad 1', content: '', topics: '' }] };

    expect(syllabusChanges(null, draft)).toEqual(['Unidades: 1 agregada, 0 quitadas, 0 editadas.']);
  });

  it('given a changed bibliography text, when compared, then the field is listed as edited', () => {
    const current = syllabusValuesFromVersion(publishedVersion);

    expect(syllabusChanges(current, { ...current, bibliographyBasic: 'Otro libro' })).toEqual([
      'Unidades: 0 agregadas, 0 quitadas, 0 editadas.',
      'Bibliografía básica: editada.',
    ]);
  });
});

describe('syllabus versions rows', () => {
  const syllabus = {
    current: { number: 2 },
    draft: { number: 3, updatedAt: '2026-12-02T10:00:00Z' },
    versions: [
      { number: 1, publishedAt: '2026-11-01T10:00:00Z', status: 'PUBLISHED' },
      { number: 2, publishedAt: '2026-12-01T10:00:00Z', status: 'PUBLISHED' },
      { number: 3, publishedAt: null, status: 'DRAFT' },
    ],
  };

  it('given an editing session, when building rows, then the draft comes first and the current version is marked as current', () => {
    const rows = syllabusVersionRows({ syllabus, isEditing: true, isDirty: false, selectedNumber: null });

    expect(rows.map((row) => [row.label, row.tag])).toEqual([
      ['Versión 3', 'Borrador'],
      ['Versión 1', 'Histórica'],
      ['Versión 2', 'Vigente'],
    ]);
  });

  it('given a historical version on screen, when building rows, then only the current row offers going back to it', () => {
    const rows = syllabusVersionRows({ syllabus, isEditing: false, isDirty: false, selectedNumber: 1 });

    expect(rows.find((row) => row.label === 'Versión 1').isShown).toBe(true);
    expect(rows.find((row) => row.label === 'Versión 1').viewNumber).toBeUndefined();
    expect(rows.find((row) => row.label === 'Versión 2').viewNumber).toBeNull();
  });
});
