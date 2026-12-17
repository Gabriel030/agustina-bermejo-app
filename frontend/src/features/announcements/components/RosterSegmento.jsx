import { TriangleAlert } from 'lucide-react';
import { DataTable } from '@/components/table/DataTable';
import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { nombreDeInstancia } from '@/lib/avisos';

function columnasDeNotas(destinatarios, segmentKey) {
  if (!segmentKey) return [];
  const campo = segmentKey.startsWith('TP_') ? 'tpScores' : segmentKey.startsWith('FINAL_') ? 'finalScores' : 'examScores';
  const numeros = new Set();
  for (const alumno of destinatarios) {
    Object.keys(alumno[campo] ?? {}).forEach((n) => numeros.add(Number(n)));
  }
  return [...numeros].sort((a, b) => a - b).map((numero) => ({ numero, campo, label: nombreDeInstancia(segmentKey, numero) }));
}

function construirColumnasDeRoster(columnasDeNota) {
  return [
    {
      id: 'legajo',
      header: 'Legajo',
      accessorFn: (alumno) => alumno.file ?? '',
      cell: ({ row }) => <span className="font-bold tabular-nums text-ink">{row.original.file ?? '—'}</span>,
      enableSorting: false,
    },
    {
      id: 'alumno',
      header: 'Alumno',
      accessorFn: (alumno) => alumno.name,
      cell: ({ row }) => <span className="text-ink-soft">{row.original.name}</span>,
      meta: { cardTitle: true },
      enableSorting: false,
    },
    ...columnasDeNota.map((columna) => ({
      id: `${columna.campo}-${columna.numero}`,
      header: columna.label,
      accessorFn: (alumno) => alumno[columna.campo]?.[columna.numero] ?? '',
      cell: ({ row }) => {
        const nota = row.original[columna.campo]?.[columna.numero];
        return (
          <span className={`tabular-nums ${nota === undefined ? 'font-bold text-warning' : 'text-ink-soft'}`}>
            {nota === undefined ? 'sin nota' : nota}
          </span>
        );
      },
      enableSorting: false,
    })),
  ];
}

export function RosterSegmento({ abierto, titulo, descripcion, destinatarios, segmentKey, isLoading, isError, onClose, paginacion }) {
  const lista = destinatarios ?? [];
  const columnas = columnasDeNotas(lista, segmentKey);
  const columnasDeRoster = construirColumnasDeRoster(columnas);

  return (
    <Dialog open={abierto} onOpenChange={(estaAbierto) => !estaAbierto && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>{titulo}</DialogTitle>
          {descripcion && <DialogDescription>{descripcion}</DialogDescription>}
        </DialogHeader>

        {paginacion && (
          <Buscador
            value={paginacion.termino}
            onChange={paginacion.onBuscar}
            placeholder="Buscar por nombre o legajo"
            ariaLabel="Buscar destinatario"
          />
        )}

        {isLoading && <Skeleton className="h-32" />}

        {isError && <EmptyState icon={TriangleAlert} title="No pudimos cargar los destinatarios" />}

        {!isLoading && !isError && lista.length === 0 && paginacion?.termino && (
          <EmptyState title="Ningún destinatario coincide con la búsqueda" />
        )}

        {!isLoading && !isError && lista.length === 0 && !paginacion?.termino && (
          <EmptyState
            title="Todavía no hay destinatarios"
            description="El grupo se calcula en el momento del envío."
          />
        )}

        {!isLoading && !isError && lista.length > 0 && (
          <div className="max-h-80 overflow-auto rounded-card border border-border">
            <DataTable
              pagination={paginacion ? { page: paginacion.pagina, totalPages: paginacion.totalPaginas, totalCount: paginacion.total } : undefined}
              onPageChange={paginacion?.onCambiarPagina}
              columns={columnasDeRoster}
              data={lista}
              getRowId={(alumno) => String(alumno.studentId)}
              minWidth={0}
              emptyState={<EmptyState title="Todavía no hay destinatarios" />}
            />
          </div>
        )}

      </DialogContent>
    </Dialog>
  );
}
