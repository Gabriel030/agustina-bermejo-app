import { describe, expect, it, vi } from 'vitest';
import { screen } from '@testing-library/react';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { useRoleCatalog } from '@/hooks/useRoleCatalog';
import { audienceLabelOf } from '@/features/news/lib/newsItems';
import { staffAudienceOptions } from '@/features/broadcasts/lib/broadcastWizard';
import { auditRoleCodes, auditRoleLabel } from '@/features/audit/lib/auditLabels';

vi.mock('@/context/AuthContext', () => ({
  useAuth: () => ({ usuario: { id: 7, roles: ['DIRECTOR'] } }),
}));

const ROLES = [
  { code: 'DIRECTOR', label: 'Director', staff: true, system: true, teaches: false, admitsPreceptorAssignment: false, assignableAsOwner: true, moneyAccess: 'FINANCE', displayOrder: 1, description: '', personCount: 1, addedCount: 0, removedCount: 0, version: 0 },
  { code: 'LIBRARIAN', label: 'Biblioteca', staff: true, system: false, teaches: false, admitsPreceptorAssignment: false, assignableAsOwner: false, moneyAccess: 'NONE', displayOrder: 8, description: '', personCount: 0, addedCount: 0, removedCount: 0, version: 0 },
];

function Probe() {
  const { roles, customRoles, labelOf } = useRoleCatalog();
  return (
    <ul>
      <li>{labelOf('LIBRARIAN')}</li>
      <li>{labelOf('DIRECTOR')}</li>
      <li>{audienceLabelOf({ audience: ['ALUMNO', 'LIBRARIAN'] }, customRoles)}</li>
      <li>{staffAudienceOptions(customRoles).map(([, label]) => label).join('|')}</li>
      <li>{auditRoleCodes(roles).map((code) => auditRoleLabel(code, labelOf)).join('|')}</li>
    </ul>
  );
}

describe('useRoleCatalog', () => {
  it('labelsARoleCreatedFromTheApiEverywhere', async () => {
    server.use(
      http.get('http://localhost:8080/me/permissions', () => HttpResponse.json({ permissionCodes: ['identity.read_staff'] })),
      http.get('http://localhost:8080/roles', () => HttpResponse.json({ roles: ROLES })),
    );

    renderWithProviders(<Probe />);

    expect(await screen.findByText('Biblioteca')).toBeInTheDocument();
    expect(screen.getByText('ADMIN')).toBeInTheDocument();
    expect(screen.getByText('Alumnos, Biblioteca')).toBeInTheDocument();
    expect(screen.getByText('ADMIN|Administración|Preceptoría|Docencia|Biblioteca')).toBeInTheDocument();
    expect(screen.getByText(/Plataforma\|Biblioteca\|Sistema$/)).toBeInTheDocument();
  });
});
