import { describe, expect, it } from 'vitest';
import { screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http } from 'msw';
import { fakeRecipients, recipientsPageResponse } from '@/test/mocks/announcementRecipientsHandler';
import { server } from '@/test/mocks/server';
import { renderWithProviders } from '@/test/renderWithProviders';
import { RosterSegmento } from './RosterSegmento';
import { TAMANIO_PAGINA_DESTINATARIOS, useRosterDeAviso } from '../hooks/useAvisos';

const API = 'http://localhost:8080';

function RosterDePrueba() {
  const { query, paginacion } = useRosterDeAviso(10);
  return (
    <RosterSegmento
      abierto
      titulo="Toda la comisión"
      descripcion={`Les llegó a ${query.data?.total ?? '—'} alumnos`}
      destinatarios={query.data?.items}
      isLoading={query.isLoading}
      isError={query.isError}
      onClose={() => {}}
      paginacion={paginacion}
    />
  );
}

function mockRecipients(count) {
  const requested = [];
  const all = fakeRecipients(count);
  server.use(
    http.get(`${API}/announcements/10/recipients`, ({ request }) => {
      requested.push(new URL(request.url).search);
      return recipientsPageResponse(request, all);
    }),
  );
  return requested;
}

describe('roster of a sent announcement', () => {
  it('requests one page, shows the total from the header and does not render the rest', async () => {
    const requested = mockRecipients(230);
    renderWithProviders(<RosterDePrueba />);

    expect(await screen.findByText('Alumno 001')).toBeInTheDocument();
    expect(screen.getByText('Les llegó a 230 alumnos')).toBeInTheDocument();
    expect(screen.queryByText(`Alumno ${String(TAMANIO_PAGINA_DESTINATARIOS + 1).padStart(3, '0')}`)).not.toBeInTheDocument();
    expect(screen.getByText('Página 1 de 5')).toBeInTheDocument();
    expect(requested).toEqual([`?page=0&size=${TAMANIO_PAGINA_DESTINATARIOS}`]);
  });

  it('asks the server for the next page when the user moves forward', async () => {
    const requested = mockRecipients(230);
    renderWithProviders(<RosterDePrueba />);
    await screen.findByText('Alumno 001');

    await userEvent.click(screen.getByRole('button', { name: /Siguiente/ }));

    expect(await screen.findByText('Alumno 051')).toBeInTheDocument();
    expect(requested.at(-1)).toBe(`?page=1&size=${TAMANIO_PAGINA_DESTINATARIOS}`);
  });

  it('searches on the server by name or file after the debounce and goes back to the first page', async () => {
    const requested = mockRecipients(230);
    renderWithProviders(<RosterDePrueba />);
    await screen.findByText('Alumno 001');
    await userEvent.click(screen.getByRole('button', { name: /Siguiente/ }));
    await screen.findByText('Alumno 051');

    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar destinatario' }), 'L-230');

    expect(await screen.findByText('Alumno 230')).toBeInTheDocument();
    expect(screen.queryByText('Alumno 051')).not.toBeInTheDocument();
    expect(screen.getByText('Les llegó a 1 alumnos')).toBeInTheDocument();
    expect(requested.at(-1)).toBe(`?page=0&size=${TAMANIO_PAGINA_DESTINATARIOS}&search=L-230`);
  });

  it('tells the user when the search matches nobody', async () => {
    mockRecipients(30);
    renderWithProviders(<RosterDePrueba />);
    await screen.findByText('Alumno 001');

    await userEvent.type(screen.getByRole('searchbox', { name: 'Buscar destinatario' }), 'zzz');

    expect(await screen.findByText('Ningún destinatario coincide con la búsqueda')).toBeInTheDocument();
  });
});
