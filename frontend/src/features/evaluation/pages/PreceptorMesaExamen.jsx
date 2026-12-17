import { useState } from 'react';
import { ChevronsUpDownIcon, Plus } from 'lucide-react';
import { Link, useSearchParams } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { StatCard } from '@/components/StatCard';
import { StatusPill } from '@/components/StatusPill';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { Popover, PopoverContent, PopoverTrigger } from '@/components/ui/popover';
import { Command, CommandEmpty, CommandGroup, CommandInput, CommandItem, CommandList } from '@/components/ui/command';
import { useRoleBasePath } from '@/features/academic-structure';
import { saveBlob } from '@/lib/saveBlob';
import { formatearFecha } from '@/lib/comisiones';
import { ReprogramarMesaDialog } from '@/features/evaluation/components/ReprogramarMesaDialog';
import { CancelarMesaDialog } from '@/features/evaluation/components/CancelarMesaDialog';
import { boardRoleCaps } from '@/features/evaluation/lib/examBoardGrades';
import { ExamBoardGradesSection } from '@/features/evaluation/components/ExamBoardGradesSection';
import { ExamCertificatesSection } from '@/features/evaluation/components/ExamCertificatesSection';
import { canCreateExamBoard } from '@/features/evaluation/lib/examBoardForm';
import { certificateCaps } from '@/features/evaluation/lib/examCertificates';
import { useMesas, useMesa, useAnotados, useInstructores, useAsignarTribunal, useCerrarActa, useDarDeBajaInscripcion, useReprogramarMesa, useCancelarMesa, useDescargarActaMesa } from '@/features/evaluation/hooks/useMesasDeExamen';

const ESTADO_MESA = {
  SCHEDULED: { label: 'Agendada', tone: 'accent' }, CLOSED: { label: 'Cerrada', tone: 'neutral' },
  CANCELED: { label: 'Cancelada', tone: 'danger' },
};
const MENSAJES_ERROR_MESA = {
  EXAM_BOARD_NOT_YET_TAKEN: 'Todavía no se tomó el examen: el acta se cierra después de la fecha de la mesa.',
  EXAM_BOARD_CLOSED: 'La mesa ya está cerrada: no se puede modificar.',
  EXAM_BOARD_HAS_GRADES: 'Hay alumnos con nota final cargada: no se puede reprogramar ni cancelar la mesa.',
  EXAM_DATE_ON_HOLIDAY: 'La fecha elegida es feriado o no es un día hábil. Elegí otra fecha.',
  EXAM_BOARD_NOT_FOUND: 'No encontramos la mesa. Puede haber sido eliminada; actualizá la pantalla.',
  EXAM_BOARD_REGISTRATION_NOT_FOUND: 'No encontramos la inscripción. Actualizá la pantalla e intentá de nuevo.',
  EXAM_BOARD_REGISTRATION_NOT_WITHDRAWABLE: 'Esta inscripción ya no se puede dar de baja.',
  INSTRUCTOR_NOT_FOUND: 'No encontramos al docente elegido. Probá con otro.',
};

const TITULO_VACIO = {
  SCHEDULED: 'Todavía no hay mesas agendadas',
  CLOSED: 'Todavía no hay mesas cerradas',
  CANCELED: 'Todavía no hay mesas canceladas',
};

function mensajeErrorMesa(e) {
  return MENSAJES_ERROR_MESA[e.code] ?? e.message;
}

function iniciales(nombre) {
  return nombre.split(' ').map((p) => p[0]).slice(0, 2).join('').toUpperCase();
}

function AvatarTribunal({ tribunal }) {
  if (!tribunal || tribunal.length === 0) {
    return <div className="mt-2 text-size-13 text-ink-faint">Sin asignar</div>;
  }
  const visibles = tribunal.slice(0, 2);
  const restantes = tribunal.length - visibles.length;
  return (
    <div className="mt-2 flex" title={tribunal.map((t) => t.name).join(', ')}>
      {visibles.map((t, i) => (
        <div
          key={t.id}
          className={`flex h-8 w-8 items-center justify-center rounded-control border-2 border-surface bg-primary text-size-12 font-bold text-on-accent ${i === 0 ? '' : '-ml-1.5'}`}
        >
          {iniciales(t.name)}
        </div>
      ))}
      {restantes > 0 && (
        <div className="flex h-8 w-8 items-center justify-center rounded-control border-2 border-surface -ml-1.5 bg-neutral-ink text-size-12 font-bold text-on-accent">
          +{restantes}
        </div>
      )}
    </div>
  );
}

function ModalAsignarTribunal({ open, onClose, onAsignar, asignando }) {
  const { data: instructores } = useInstructores();
  const [instructorId, setInstructorId] = useState('');

  return (
    <Dialog open={open} onOpenChange={(o) => !o && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Asignar tribunal</DialogTitle>
          <DialogDescription>Elegí un docente para sumarlo al tribunal de esta mesa.</DialogDescription>
        </DialogHeader>
        <Select value={instructorId} onValueChange={setInstructorId}>
          <SelectTrigger><SelectValue placeholder="Elegí un docente" /></SelectTrigger>
          <SelectContent>
            {(instructores ?? []).map((i) => <SelectItem key={i.id} value={String(i.id)}>{i.name}</SelectItem>)}
          </SelectContent>
        </Select>
        <DialogFooter>
          <Button variant="outline" onClick={onClose} className="min-h-11 md:min-h-8">Cerrar</Button>
          <Button
            variant="primary"
            disabled={!instructorId || asignando}
            onClick={() => {
              onAsignar(Number(instructorId));
              setInstructorId('');
            }}
            className="min-h-11 md:min-h-8"
          >
            Agregar al tribunal
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

function DetalleMesa({ mesaId, role, onBack }) {
  const mesaQuery = useMesa(mesaId);
  const anotadosQuery = useAnotados(mesaId);
  const { data: mesa, isLoading: cargandoMesa } = mesaQuery;
  const { data: anotados, isLoading: cargandoAnotados } = anotadosQuery;
  const asignarTribunal = useAsignarTribunal(mesaId);
  const cerrarActa = useCerrarActa(mesaId);
  const darDeBaja = useDarDeBajaInscripcion(mesaId);
  const reprogramar = useReprogramarMesa(mesaId);
  const cancelar = useCancelarMesa(mesaId);
  const descargarActa = useDescargarActaMesa(mesaId);

  const [modalTribunal, setModalTribunal] = useState(false);
  const [confirmarCierre, setConfirmarCierre] = useState(false);
  const [cerrando, setCerrando] = useState(false);
  const [reprogramando, setReprogramando] = useState(false);
  const [cancelando, setCancelando] = useState(false);

  const fallida = mesaQuery.isError ? mesaQuery : anotadosQuery.isError ? anotadosQuery : null;
  if (fallida) {
    return <LoadErrorState error={fallida.error} resource="la mesa de examen" onRetry={() => fallida.refetch()} />;
  }
  if (cargandoMesa || cargandoAnotados || !mesa) {
    return (
      <div className="flex flex-col gap-4 pt-4">
        <Skeleton className="h-24" />
        <Skeleton className="h-40" />
      </div>
    );
  }

  const cancelada = mesa.status === 'CANCELED';
  const soloLectura = mesa.status === 'CLOSED' || cancelada;
  const materia = mesa.subjectName ?? mesa.courseSubjectName ?? 'Materia';
  const inscriptos = (anotados ?? []).filter((a) => a.status !== 'WITHDRAWN').length;
  const conNotaFinal = (anotados ?? []).some((a) => a.finalScore != null);
  const modificable = mesa.status === 'SCHEDULED';
  const sinNota = (anotados ?? []).filter((a) => a.status === 'REGISTERED' && a.finalScore == null).length;
  const gestiona = boardRoleCaps(role).manages;
  const ahora = new Date();
  const examenPendiente = ahora < new Date(mesa.examDate);
  const ventanaAbierta = soloLectura
    ? false
    : mesa.registrationStart && mesa.registrationEnd
      ? ahora >= new Date(mesa.registrationStart) && ahora <= new Date(mesa.registrationEnd)
      : null;

  async function confirmarCerrarActa() {
    setCerrando(true);
    try {
      await cerrarActa.mutateAsync();
    } catch (e) {
      toast.error(mensajeErrorMesa(e));
    } finally {
      setConfirmarCierre(false);
      setCerrando(false);
    }
  }

  async function descargarActaPdf() {
    try {
      const { blob, filename } = await descargarActa.mutateAsync();
      saveBlob(blob, filename === 'archivo' ? 'acta-mesa-de-examen.pdf' : filename);
    } catch (e) {
      toast.error(mensajeErrorMesa(e));
    }
  }

  function enviarReprogramacion(payload) {
    reprogramar.mutate(payload, {
      onSuccess: () => {
        setReprogramando(false);
        toast.success('Mesa reprogramada.');
      },
      onError: (e) => toast.error(mensajeErrorMesa(e)),
    });
  }

  function enviarCancelacion(motivo) {
    cancelar.mutate(motivo, {
      onSuccess: () => {
        setCancelando(false);
        toast.success('Mesa cancelada.');
      },
      onError: (e) => toast.error(mensajeErrorMesa(e)),
    });
  }

  return (
    <div className="flex flex-col gap-4 pt-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="font-heading text-size-20 font-bold text-ink">Mesa de examen · {materia}</h2>
          <p className="mt-0.5 text-size-14 text-ink-soft">{formatearFecha(mesa.examDate)}</p>
          {mesa.rescheduledFrom && (
            <p className="mt-0.5 text-size-12-5 text-ink-faint">Reprogramada · estaba fijada para el {formatearFecha(mesa.rescheduledFrom)}</p>
          )}
        </div>
        <StatusPill tone={ESTADO_MESA[mesa.status]?.tone ?? 'neutral'}>{ESTADO_MESA[mesa.status]?.label ?? mesa.status}</StatusPill>
      </div>

      {cancelada && (
        <Card className="flex flex-col gap-1 p-4" role="status">
          <div className="text-size-13 font-bold uppercase tracking-wide text-danger">Mesa cancelada</div>
          <div className="text-size-14 text-ink">{mesa.cancelReason}</div>
          {mesa.canceledAt && <div className="text-size-12-5 text-ink-faint">Cancelada el {formatearFecha(mesa.canceledAt)}</div>}
        </Card>
      )}

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <StatCard label="Inscriptos">
          <div className="font-heading text-size-22 font-bold text-ink">{inscriptos}</div>
        </StatCard>
        <StatCard label="Tribunal">
          <AvatarTribunal tribunal={mesa.tribunal} />
        </StatCard>
        <StatCard label="Ventana de inscripción">
          <div className="font-heading text-size-17 font-bold text-ink">
            {ventanaAbierta == null ? '-' : ventanaAbierta ? 'Abierta' : 'Cerrada'}
          </div>
        </StatCard>
      </div>

      <Card className="flex flex-col gap-3 p-4">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="font-heading text-size-16 font-semibold text-ink">Alumnos anotados</div>
          <div className="flex flex-wrap gap-2">
            {!cancelada && (
              <Button variant="outline" size="sm" className="min-h-11 md:min-h-8" disabled={descargarActa.isPending} onClick={descargarActaPdf}>
                Descargar acta
              </Button>
            )}
            {gestiona && <>
              <Button variant="outline" size="sm" className="min-h-11 md:min-h-8" disabled={!modificable || conNotaFinal} onClick={() => setReprogramando(true)}>
                Reprogramar
              </Button>
              <Button variant="outline" size="sm" className="min-h-11 md:min-h-8 text-danger" disabled={!modificable || conNotaFinal} onClick={() => setCancelando(true)}>
                Cancelar mesa
              </Button>
              <Button variant="outline" size="sm" className="min-h-11 md:min-h-8" disabled={soloLectura} onClick={() => setModalTribunal(true)}>
                Asignar tribunal
              </Button>
              <Button variant="primary" size="sm" className="min-h-11 md:min-h-8" disabled={soloLectura || cerrando || examenPendiente} onClick={() => setConfirmarCierre(true)}>
                Cerrar acta
              </Button>
            </>}
          </div>
        </div>
        {gestiona && modificable && conNotaFinal && (
          <div className="text-size-12 font-semibold text-danger" role="alert">
            Hay alumnos con nota final cargada: no se puede reprogramar ni cancelar la mesa.
          </div>
        )}
        {gestiona && !soloLectura && examenPendiente && (
          <div className="text-size-12 text-ink-faint">El acta se cierra después del examen, cuando ya se pueden cargar las notas.</div>
        )}
        <ExamBoardGradesSection
          mesa={mesa}
          rows={anotados ?? []}
          role={role}
          canWithdraw={gestiona && !soloLectura}
          onWithdraw={(id) => darDeBaja.mutate(id, { onError: (e) => toast.error(mensajeErrorMesa(e)) })}
          withdrawing={darDeBaja.isPending}
        />
      </Card>

      {certificateCaps(role).issues && mesa.status === 'CLOSED' && <ExamCertificatesSection mesaId={mesaId} role={role} onBack={onBack} />}

      {reprogramando && (
        <ReprogramarMesaDialog open onClose={() => setReprogramando(false)} mesa={mesa} enviando={reprogramar.isPending} onConfirmar={enviarReprogramacion} />
      )}
      {cancelando && (
        <CancelarMesaDialog open onClose={() => setCancelando(false)} enviando={cancelar.isPending} inscriptos={inscriptos} onConfirmar={enviarCancelacion} />
      )}

      <ModalAsignarTribunal
        open={modalTribunal}
        onClose={() => setModalTribunal(false)}
        asignando={asignarTribunal.isPending}
        onAsignar={(instructorId) => asignarTribunal.mutate(instructorId, { onError: (e) => toast.error(mensajeErrorMesa(e)) })}
      />

      <Dialog open={confirmarCierre} onOpenChange={setConfirmarCierre}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>¿Cerrar el acta de esta mesa?</DialogTitle>
            <DialogDescription>
              Una vez cerrada, la mesa queda de solo lectura: no se puede volver a asignar tribunal ni modificar inscriptos. Esta acción no se puede deshacer.
            </DialogDescription>
          {sinNota > 0 && (
            <p className="text-size-14 font-semibold text-danger" role="alert">
              {sinNota === 1 ? 'Hay 1 alumno anotado sin nota.' : `Hay ${sinNota} alumnos anotados sin nota.`} Al cerrar el acta {sinNota === 1 ? 'queda' : 'quedan'} como Ausente.
            </p>
          )}
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" onClick={() => setConfirmarCierre(false)} className="min-h-11 md:min-h-8">Volver</Button>
            <Button variant="primary" disabled={cerrando} onClick={confirmarCerrarActa} className="min-h-11 md:min-h-8">Cerrar acta</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>
    </div>
  );
}

function opcionMesa(m) {
  return `${m.subjectName ?? m.courseSubjectName ?? 'Materia'} · ${formatearFecha(m.examDate)}`;
}

function BuscadorMesas({ mesas, mesaId, onElegir }) {
  const [abierto, setAbierto] = useState(false);
  const seleccionada = mesas.find((m) => String(m.id) === String(mesaId));

  return (
    <Popover open={abierto} onOpenChange={setAbierto}>
      <PopoverTrigger asChild>
        <Button type="button" variant="outline" className="min-h-11 md:min-h-8 w-full justify-between gap-2 border-input bg-transparent px-2.5 font-normal text-ink sm:w-[340px]">
          <span className="truncate">{seleccionada ? opcionMesa(seleccionada) : 'Buscar una mesa por materia...'}</span>
          <ChevronsUpDownIcon className="size-4 shrink-0 text-ink-faint" />
        </Button>
      </PopoverTrigger>
      <PopoverContent className="w-[340px] p-0" align="start">
        <Command>
          <CommandInput placeholder="Buscar por materia..." />
          <CommandList>
            <CommandEmpty>No se encontró ninguna mesa.</CommandEmpty>
            <CommandGroup>
              {mesas.map((m) => (
                <CommandItem
                  key={m.id}
                  value={m.subjectName ?? m.courseSubjectName ?? 'Materia'}
                  onSelect={() => {
                    onElegir(String(m.id));
                    setAbierto(false);
                  }}
                >
                  {opcionMesa(m)}
                </CommandItem>
              ))}
            </CommandGroup>
          </CommandList>
        </Command>
      </PopoverContent>
    </Popover>
  );
}

const MESA_ESTADOS = [
  { value: 'SCHEDULED', label: 'Agendadas' },
  { value: 'CLOSED', label: 'Cerradas' },
  { value: 'CANCELED', label: 'Canceladas' },
];

export function PreceptorMesaExamen({ role = 'preceptor' }) {
  const [tab, setTab] = useState('SCHEDULED');
  const basePath = useRoleBasePath();
  const [searchParams] = useSearchParams();
  const [mesaId, setMesaId] = useState(() => searchParams.get('mesa'));
  const { data: mesas, isLoading } = useMesas(tab);

  function cambiarTab(nuevoTab) {
    setTab(nuevoTab);
    setMesaId(null);
  }

  const lista = mesas ?? [];

  return (
    <PageContainer
      title="Mesa de examen"
      action={
        <div className="flex flex-wrap items-center gap-3">
          {canCreateExamBoard(role) && (
            <Button asChild variant="primary" className="min-h-11 md:min-h-8">
              <Link to={`${basePath}/mesas-de-examen/nuevo`}>
                <Plus aria-hidden="true" />
                Nuevo llamado
              </Link>
            </Button>
          )}
        </div>
      }
    >
      <KpiSegmentedGroup label="Filtrar por estado">
        {MESA_ESTADOS.map(({ value, label }) => (
          <KpiFilterChip key={value} variant="segmented" label={label} pressed={tab === value} onClick={() => cambiarTab(value)} />
        ))}
      </KpiSegmentedGroup>
      {isLoading ? (
        <Skeleton className="h-40" />
      ) : lista.length === 0 ? (
        <Card className="p-4">
          <EmptyState title={TITULO_VACIO[tab]} />
        </Card>
      ) : (
        <div className="flex flex-col gap-4">
          <BuscadorMesas mesas={lista} mesaId={mesaId} onElegir={setMesaId} />
          {!mesaId ? (
            <Card className="p-4">
              <EmptyState title="Elegí una mesa" description="Buscá arriba la mesa de examen sobre la que querés trabajar." />
            </Card>
          ) : (
            <DetalleMesa key={mesaId} mesaId={mesaId} role={role} onBack={() => setMesaId(null)} />
          )}
        </div>
      )}
    </PageContainer>
  );
}
