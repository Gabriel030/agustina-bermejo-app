import { describe, expect, it, vi } from 'vitest';
import { renderHook } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import { useBreadcrumb } from '@/hooks/useBreadcrumb';
import { writeTabRole } from '@/lib/activeRole';

vi.mock('@/hooks/useActiveRole', async () => await import('@/test/activeRoleFromUrl'));

function labelsFor(url, role) {
  if (role) writeTabRole(role);
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  const wrapper = ({ children }) => (
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[url]}>{children}</MemoryRouter>
    </QueryClientProvider>
  );
  const { result } = renderHook(() => useBreadcrumb(), { wrapper });
  return result.current.map((item) => item.label);
}

describe('useBreadcrumb en Preceptores', () => {
  it.each(['DIRECTOR', 'ADMINISTRATIVO'])('%s ve solo la pantalla', (role) => {
    expect(labelsFor('/preceptores', role)).toEqual(['Preceptores']);
  });
});

describe('useBreadcrumb en la bandeja de aprobaciones', () => {
  it.each([
    ['ADMINISTRATIVO', 'Pedido N.º 12'],
    ['SUBDIRECTOR', 'Pedido N.º 12'],
  ])('%s muestra el pedido dentro de Aprobaciones', (role, label) => {
    expect(labelsFor('/aprobaciones/12', role)).toEqual(['Aprobaciones', label]);
  });

  it('sends a subdirector back to its own Aprobaciones', () => {
    writeTabRole('SUBDIRECTOR');
    const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    const wrapper = ({ children }) => (
      <QueryClientProvider client={client}>
        <MemoryRouter initialEntries={['/aprobaciones/12']}>{children}</MemoryRouter>
      </QueryClientProvider>
    );
    const { result } = renderHook(() => useBreadcrumb(), { wrapper });
    expect(result.current[0].to).toBe('/aprobaciones');
  });
});

describe('useBreadcrumb en Mis carreras', () => {
  it.each([
    ['tramites', 'Trámites'],
    ['egreso', 'Trámites'],
    ['plan-de-estudio', 'Plan de estudio'],
    ['mesas-de-examen', 'Mesas de examen'],
    ['notas', 'Notas'],
    ['asistencia', 'Asistencia'],
  ])('la pestaña %s se muestra como %s', (tab, label) => {
    expect(labelsFor(`/alumno/mis-carreras?tab=${tab}`)).toEqual(['Mis carreras', label]);
  });

  it('la pestaña por defecto no agrega un tramo', () => {
    expect(labelsFor('/alumno/mis-carreras')).toEqual(['Mis carreras']);
  });
});
