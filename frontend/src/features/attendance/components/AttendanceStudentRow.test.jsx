import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { AttendanceStudentRow } from './AttendanceStudentRow';

const STUDENT = {
  enrollmentId: 1,
  studentName: 'Mateo Benítez',
  attemptNumber: 1,
  absenceStanding: {
    classesHeld: 12,
    countableAbsences: 0,
    pendingJustificationAbsences: 0,
    absencePercent: 0,
    maxAbsencePercent: 25,
    allowedAbsences: 3,
    remainingAbsences: 3,
    exceedsAbsenceLimit: false,
  },
};

function renderRow(props) {
  return render(
    <ul>
      <AttendanceStudentRow student={STUDENT} status="PRESENT" onChangeStatus={() => {}} locked={false} {...props} />
    </ul>,
  );
}

describe('AttendanceStudentRow cohort mark', () => {
  it('showsTheOtherCohortMarkNextToTheName', () => {
    renderRow({ otherCohort: '2020-1C' });

    expect(screen.getByRole('button', { name: /Cohorte 2020-1C, distinta a la de la comisión/ })).toBeInTheDocument();
  });

  it('showsNoMarkWhenTheCohortMatchesTheCommission', () => {
    renderRow({ otherCohort: null });

    expect(screen.queryByRole('button', { name: /Cohorte/ })).not.toBeInTheDocument();
  });
});
