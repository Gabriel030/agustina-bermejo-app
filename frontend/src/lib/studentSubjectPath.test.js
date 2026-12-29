import { describe, expect, it, vi } from 'vitest';
import { studentSubjectPath, subjectRowProps } from './studentSubjectPath';

const click = (html, selector) => {
  const row = document.createElement('div');
  row.innerHTML = html;
  return { target: row.querySelector(selector) };
};

describe('studentSubjectPath', () => {
  it('has no path without a current enrollment', () => {
    expect(studentSubjectPath(null)).toBeNull();
    expect(subjectRowProps(null, vi.fn())).toEqual({});
  });

  it('navigates on a plain click and ignores controls', () => {
    const navigate = vi.fn();
    const { onClick } = subjectRowProps(studentSubjectPath(7), navigate);

    onClick(click('<button>x</button>', 'button'));
    expect(navigate).not.toHaveBeenCalled();

    onClick(click('<span>x</span>', 'span'));
    expect(navigate).toHaveBeenCalledWith('/alumno/mis-carreras/materias/7');
  });
});
