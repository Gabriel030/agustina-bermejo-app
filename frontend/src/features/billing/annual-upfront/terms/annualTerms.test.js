import { describe, expect, it } from 'vitest';
import { publisherLabelOf } from './annualTerms';

describe('publisherLabelOf', () => {
  it('showsSystemWhenThereIsNoPublisherPerson', () => {
    expect(publisherLabelOf({ publishedByPersonId: null })).toBe('Sistema');
    expect(publisherLabelOf({})).toBe('Sistema');
  });

  it('showsThePublisherNameWhenTheServerSendsIt', () => {
    expect(publisherLabelOf({ publishedByPersonId: 7, publishedByName: 'Director Demo' })).toBe('Director Demo');
  });

  it('showsPersonIdWhenThereIsNoName', () => {
    expect(publisherLabelOf({ publishedByPersonId: 7 })).toBe('Persona #7');
  });
});
