import { describe, expect, it } from 'vitest';
import {
  emptySyllabusValues,
  splitLines,
  syllabusCandidates,
  syllabusDraftRequest,
  syllabusFilterCandidates,
  syllabusOwner,
  syllabusValuesFromVersion,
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

    expect(values.learningOutcomes).toBe('Identifica estructuras\nDescribe procesos');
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
      learningOutcomes: ' Primera \n\n  Segunda  \n',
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
