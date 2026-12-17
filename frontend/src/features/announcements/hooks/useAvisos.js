import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { apiFetch, apiFetchWithTotal } from '@/api/client';
import { useDebouncedValue } from '@/hooks/useDebouncedValue';

export const TAMANIO_PAGINA_DESTINATARIOS = 50;
const TAMANIO_LOTE_DESTINATARIOS = 500;
const ESPERA_BUSQUEDA_MS = 300;

export function rutaDeSeccion(tipo) {
  return tipo === 'COURSE' ? 'course-sections' : 'subject-sections';
}

export function useAvisos(sectionId, tipo) {
  const base = rutaDeSeccion(tipo);
  return useQuery({
    queryKey: [base, sectionId, 'announcements'],
    queryFn: () => apiFetch(`/${base}/${sectionId}/announcements`),
    enabled: !!sectionId,
  });
}

function rutaDeDestinatarios(announcementId, pagina, tamanio, busqueda) {
  const params = new URLSearchParams({ page: String(pagina - 1), size: String(tamanio) });
  if (busqueda) params.set('search', busqueda);
  return `/announcements/${announcementId}/recipients?${params}`;
}

export function useDestinatariosDeAviso(announcementId, { pagina = 1, busqueda = '' } = {}) {
  return useQuery({
    queryKey: ['announcements', announcementId, 'recipients', { pagina, busqueda }],
    queryFn: () => apiFetchWithTotal(rutaDeDestinatarios(announcementId, pagina, TAMANIO_PAGINA_DESTINATARIOS, busqueda)),
    enabled: !!announcementId,
    placeholderData: keepPreviousData,
  });
}

export function useRosterDeAviso(announcementId) {
  const [termino, setTermino] = useState('');
  const [pagina, setPagina] = useState(1);
  const busqueda = useDebouncedValue(termino.trim(), ESPERA_BUSQUEDA_MS);
  const query = useDestinatariosDeAviso(announcementId, { pagina, busqueda });
  const total = query.data?.total ?? 0;
  const paginacion = {
    termino,
    onBuscar: (valor) => {
      setTermino(valor);
      setPagina(1);
    },
    pagina,
    total,
    totalPaginas: Math.max(1, Math.ceil(total / TAMANIO_PAGINA_DESTINATARIOS)),
    onCambiarPagina: setPagina,
  };
  return { query, paginacion };
}

async function traerTodosLosDestinatarios(announcementId) {
  const todos = [];
  let pagina = 1;
  for (;;) {
    const lote = await apiFetchWithTotal(rutaDeDestinatarios(announcementId, pagina, TAMANIO_LOTE_DESTINATARIOS, ''));
    todos.push(...lote.items);
    if (lote.items.length < TAMANIO_LOTE_DESTINATARIOS || todos.length >= lote.total) return todos;
    pagina += 1;
  }
}

export function useTodosLosDestinatariosDeAviso(announcementId) {
  return useQuery({
    queryKey: ['announcements', announcementId, 'recipients', 'all'],
    queryFn: () => traerTodosLosDestinatarios(announcementId),
    enabled: !!announcementId,
  });
}

export function useReadReceiptsDeSeccion(sectionId, tipo) {
  const base = rutaDeSeccion(tipo);
  return useQuery({
    queryKey: [base, sectionId, 'announcements', 'read-receipts'],
    queryFn: () => apiFetch(`/${base}/${sectionId}/announcements/read-receipts`),
    enabled: !!sectionId && !!tipo,
  });
}
