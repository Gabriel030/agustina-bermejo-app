import { TriangleAlert, Megaphone } from 'lucide-react';
import { useMemo, useState } from 'react';
import { DataTable } from '@/components/table/DataTable';
import { Card } from '@/components/Card';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogFooter,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog';
import { columnasDeAvisos } from './columnasDeAvisos';
import { DetalleDeAviso } from './DetalleDeAviso';
import { RosterSegmento } from './RosterSegmento';
import { useRosterDeAviso } from '../hooks/useAvisos';
import { SendNowDialog } from './SendNowDialog';

function SiluetaDeTabla() {
  return (
    <div className="flex flex-col gap-2 p-4">
      <Skeleton className="h-8" />
      <Skeleton className="h-12" />
      <Skeleton className="h-12" />
      <Skeleton className="h-12" />
    </div>
  );
}

export function TablaAvisos({ avisos, isLoading, isError, onReintentar, soloLectura, onNuevoAviso, onEditar, onEliminar, eliminando, onVerQuienLoAbrio, sectionId, type }) {
  const [aEliminar, setAEliminar] = useState(null);
  const [toSend, setToSend] = useState(null);
  const [verDestinatariosDe, setVerDestinatariosDe] = useState(null);
  const columnas = useMemo(() => columnasDeAvisos({ onVerDestinatarios: setVerDestinatariosDe }), []);

  if (isLoading) {
    return (
      <Card className="overflow-hidden p-0">
        <SiluetaDeTabla />
      </Card>
    );
  }

  if (isError) {
    return (
      <Card className="p-4">
        <EmptyState
          icon={TriangleAlert}
          title="No pudimos cargar los avisos"
          description="Puede ser un problema de conexión. Probá de nuevo en un momento."
          action={
            <Button variant="outline" onClick={onReintentar}>
              Reintentar
            </Button>
          }
        />
      </Card>
    );
  }

  const lista = avisos ?? [];

  if (lista.length === 0) {
    return (
      <Card className="p-4">
        <EmptyState
          icon={Megaphone}
          title="Todavía no publicaste avisos en esta comisión"
          description="Los avisos les llegan a tus alumnos en Novedades y en su campana de notificaciones."
          action={soloLectura ? null : <Button variant="primary" onClick={onNuevoAviso}>Nuevo aviso</Button>}
        />
      </Card>
    );
  }

  async function confirmarEliminacion() {
    await onEliminar(aEliminar);
    setAEliminar(null);
  }

  return (
    <>
      <Card className="overflow-hidden p-0">
        <div className="px-4 pt-3 text-size-12 text-ink-faint">Todos los horarios en UTC−3</div>
        <DataTable
          compact
          columns={columnas}
          data={lista}
          getRowId={(aviso) => String(aviso.id)}
          minWidth={980}
          expandLabel={(aviso) => `Ver detalle: ${aviso.title}`}
          expandOnRowClick
          emptyState={<EmptyState icon={Megaphone} title="Todavía no publicaste avisos en esta comisión" />}
          renderExpanded={(row) => (
            <DetalleDeAviso
              aviso={row.original}
              soloLectura={soloLectura || row.original.modifiable === false}
              onEditar={onEditar}
              onEliminar={setAEliminar}
              onSendNow={setToSend}
              onVerDestinatarios={setVerDestinatariosDe}
              onVerQuienLoAbrio={onVerQuienLoAbrio}
            />
          )}
        />
      </Card>

      <RosterDeAvisoEnviado aviso={verDestinatariosDe} onClose={() => setVerDestinatariosDe(null)} />

      {toSend && <SendNowDialog announcement={toSend} sectionId={sectionId} type={type} onClose={() => setToSend(null)} />}

      <Dialog open={!!aEliminar} onOpenChange={(abierto) => !abierto && setAEliminar(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>Eliminar “{aEliminar?.title}”</DialogTitle>
            <DialogDescription>
              {aEliminar?.status === 'SCHEDULED'
                ? 'Todavía no se envió, así que no les va a quedar ningún rastro a tus alumnos.'
                : 'El aviso desaparece de Novedades y de la campana de quienes todavía no lo leyeron.'}
            </DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" autoFocus onClick={() => setAEliminar(null)}>
              Volver
            </Button>
            <Button variant="destructive" loading={eliminando} onClick={confirmarEliminacion}>
              Eliminar aviso
            </Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </>
  );
}

function RosterDeAvisoEnviado({ aviso, onClose }) {
  const { query, paginacion } = useRosterDeAviso(aviso?.id);
  const { data: destinatarios, isLoading, isError } = query;
  const programado = aviso?.status === 'SCHEDULED';

  return (
    <RosterSegmento
      abierto={!!aviso}
      titulo={aviso?.audienceLabel ?? ''}
      descripcion={
        programado
          ? 'Todavía no se envió, así que no hay destinatarios: el grupo se calcula en el momento del envío.'
          : `Les llegó a ${destinatarios?.total ?? '—'} alumnos cuando se envió el aviso.`
      }
      destinatarios={destinatarios?.items}
      paginacion={paginacion}
      isLoading={isLoading}
      isError={isError}
      onClose={onClose}
    />
  );
}
