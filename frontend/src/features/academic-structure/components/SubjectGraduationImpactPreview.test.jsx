import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { describeError } from '@/api/describeError';
import { SubjectGraduationImpactPreview } from './SubjectGraduationImpactPreview';

function affectedStudent(index) {
  return {
    programEnrollmentId: index,
    studentName: `Alumno ${index}`,
    subjectApproved: true,
    eligibleToCompleteNow: true,
    eligibleToCompleteAfter: false,
  };
}

function impactWith(affectedCount, affected) {
  return { subjectId: 5, excludedFromGraduation: true, affectedCount, affected };
}

describe('SubjectGraduationImpactPreview', () => {
  it('lists only the first five affected students and says how many there are', () => {
    const affected = Array.from({ length: 7 }, (_, index) => affectedStudent(index + 1));

    render(<SubjectGraduationImpactPreview impact={impactWith(7, affected)} />);

    expect(screen.getByText('Alumno 5')).toBeInTheDocument();
    expect(screen.queryByText('Alumno 6')).toBeNull();
    expect(screen.getByText('Mostrando 5 de 7. Rige solo para cálculos nuevos.')).toBeInTheDocument();
  });

  it('shows every affected student without the truncation note when they all fit', () => {
    const affected = [affectedStudent(1), affectedStudent(2)];

    render(<SubjectGraduationImpactPreview impact={impactWith(2, affected)} />);

    expect(screen.getByText('Alumno 2')).toBeInTheDocument();
    expect(screen.queryByText(/Mostrando/)).toBeNull();
  });

  it('shows that no enrollment changes when nobody is affected', () => {
    render(<SubjectGraduationImpactPreview impact={impactWith(0, [])} />);

    expect(screen.getByText('Ninguna matrícula cambia de estado con esta opción.')).toBeInTheDocument();
  });

  it('shows the eligibility before and after for each affected student', () => {
    render(<SubjectGraduationImpactPreview impact={impactWith(1, [affectedStudent(1)])} />);

    expect(screen.getByText('Materia: Aprobada · Egresable: Sí → No')).toBeInTheDocument();
  });

  it('shows the error message when the preview cannot be loaded', () => {
    const error = Object.assign(new Error('boom'), { status: 500, code: 'INTERNAL_ERROR' });

    render(<SubjectGraduationImpactPreview error={error} />);

    expect(screen.getByText(describeError(error).message)).toBeInTheDocument();
    expect(screen.queryByText('Cambios por aplicar')).toBeNull();
  });
});
