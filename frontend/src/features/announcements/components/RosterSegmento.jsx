import { Buscador } from '@/components/Buscador';
import { EmptyState } from '@/components/EmptyState';
import { Paginador } from '@/components/Paginador';
import { Skeleton } from '@/components/Skeleton';
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { nombreDeInstancia } from '@/lib/avisos';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';

function columnasDeNotas(destinatarios, segmentKey) {
  if (!segmentKey) return [];
  const campo = segmentKey.startsWith('TP_') ? 'tpScores' : segmentKey.startsWith('FINAL_') ? 'finalScores' : 'examScores';
  const numeros = new Set();
  for (const alumno of destinatarios) {
    Object.keys(alumno[campo] ?? {}).forEach((n) => numeros.add(Number(n)));
  }
  return [...numeros].sort((a, b) => a - b).map((numero) => ({ numero, campo, label: nombreDeInstancia(segmentKey, numero) }));
}

export function RosterSegmento({ abierto, titulo, descripcion, destinatarios, segmentKey, isLoading, isError, onClose, paginacion }) {
  const lista = destinatarios ?? [];
  const columnas = columnasDeNotas(lista, segmentKey);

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

        {isError && <EmptyState icon="⚠️" title="No pudimos cargar los destinatarios" />}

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
          <div className="max-h-80 overflow-auto rounded-xl border border-border">
            <Table className="w-full border-collapse text-size-12-5">
              <TableHeader>
                <TableRow>
                  {['Legajo', 'Alumno', ...columnas.map((c) => c.label)].map((encabezado) => (
                    <TableHead
                      key={encabezado}
                      className="sticky top-0 border-b border-border bg-surface px-2.5 py-1.5 text-left text-size-10-5 font-bold uppercase tracking-[0.04em] text-ink-faint"
                    >
                      {encabezado}
                    </TableHead>
                  ))}
                </TableRow>
              </TableHeader>
              <TableBody>
                {lista.map((alumno) => (
                  <TableRow key={alumno.studentId} className="transition-colors hover:bg-accent-soft">
                    <TableCell className="border-b border-border/60 px-2.5 py-1.5 font-bold tabular-nums text-ink">
                      {alumno.file ?? '—'}
                    </TableCell>
                    <TableCell className="border-b border-border/60 px-2.5 py-1.5 text-ink-soft">{alumno.name}</TableCell>
                    {columnas.map((columna) => {
                      const nota = alumno[columna.campo]?.[columna.numero];
                      return (
                        <TableCell
                          key={columna.label}
                          className={`border-b border-border/60 px-2.5 py-1.5 tabular-nums ${
                            nota === undefined ? 'font-bold text-warning' : 'text-ink-soft'
                          }`}
                        >
                          {nota === undefined ? 'sin nota' : nota}
                        </TableCell>
                      );
                    })}
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>
        )}

        {paginacion && (
          <Paginador page={paginacion.pagina} totalPages={paginacion.totalPaginas} onChange={paginacion.onCambiarPagina} />
        )}
      </DialogContent>
    </Dialog>
  );
}
