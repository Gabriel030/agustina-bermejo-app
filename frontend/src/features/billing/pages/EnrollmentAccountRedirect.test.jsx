import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import { Route, Routes, useLocation } from 'react-router-dom';
import { renderWithProviders } from '@/test/renderWithProviders';
import { EnrollmentAccountRedirect } from './EnrollmentAccountRedirect';

function Destination() {
  const { pathname, search } = useLocation();
  return <div data-testid="destination">{`${pathname}${decodeURIComponent(search)}`}</div>;
}

describe('EnrollmentAccountRedirect', () => {
  it.each(['curso', 'carrera'])('sendsTheOld %s DetailToTheAccountFilteredByThatEnrollment (D-187)', (type) => {
    renderWithProviders(
      <Routes>
        <Route path={`/alumno/pagos/${type}/:enrollmentId`} element={<EnrollmentAccountRedirect type={type} />} />
        <Route path="/alumno/pagos" element={<Destination />} />
      </Routes>,
      { route: `/alumno/pagos/${type}/7` },
    );

    expect(screen.getByTestId('destination')).toHaveTextContent(`/alumno/pagos?carrera=${type}:7`);
  });
});
