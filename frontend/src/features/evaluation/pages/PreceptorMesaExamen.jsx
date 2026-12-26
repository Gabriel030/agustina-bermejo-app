import { useMemo, useState } from 'react';
import { Plus } from 'lucide-react';
import { Link, useSearchParams } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { DisabledReason } from '@/components/DisabledReason';
import { StatCard } from '@/components/StatCard';
import { StatusPill } from '@/components/StatusPill';
import { EmptyState } from '@/components/EmptyState';
import { Skeleton } from '@/components/Skeleton';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Button } from '@/components/ui/button';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { useRoleBasePath } from '@/features/academic-structure';
import { saveBlob } from '@/lib/saveBlob';
import { formatearFecha } from '@/lib/comisiones';
import { ReprogramarMesaDialog } from '@/features/evaluation/components/ReprogramarMesaDialog';
import { CancelarMesaDialog } from '@/features/evaluation/components/CancelarMesaDialog';
import { CupoMesaDialog } from '@/features/evaluation/components/CupoMesaDialog';
import { ReabrirMesaDialog } from '@/features/evaluation/components/ReabrirMesaDialog';
import { ReemplazarMiembroDialog } from '@/features/evaluation/components/ReemplazarMiembroDialog';
import { TribunalMembersList } from '@/features/evaluation/components/TribunalMembersList';
import { boardRoleCaps } from '@/features/evaluation/lib/examBoardGrades';
import { ExamBoardGradesSection } from '@/features/evaluation/components/ExamBoardGradesSection';
import { ExamCertificatesSection } from '@/features/evaluation/components/ExamCertificatesSection';
import { canCreateExamBoard } from '@/features/evaluation/lib/examBoardForm';
import { certificateCaps } from '@/features/evaluation/lib/examCertificates';
import { buildExamBoardListColumns } from '@/features/evaluation/components/examBoardListColumns';
import { EXAM_BOARD_EMPTY_TITLE, EXAM_BOARD_SEGMENTS, countExamBoardsByStatus, examBoardSegment, filterExamBoards } from '@/features/evaluation/lib/examBoardList';
import { useMesas, useMesa, useAnotados, useInstructores, useAsignarTribunal, useCerrarActa, useDarDeBajaInscripcion, useReprogramarMesa, useCancelarMesa, useDescargarActaMesa, useQuitarMiembroTribunal, useReemplazarMiembroTribunal, useCambiarCupoMesa, useReabrirMesa } from '@/features/evaluation/hooks/useMesasDeExamen';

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
  const quitarMiembro = useQuitarMiembroTribunal(mesaId);
  const reemplazarMiembro = useReemplazarMiembroTribunal(mesaId);
  const cambiarCupo = useCambiarCupoMesa(mesaId);
  const reabrir = useReabrirMesa(mesaId);

  const [modalTribunal, setModalTribunal] = useState(false);
  const [confirmarCierre, setConfirmarCierre] = useState(false);
  const [cerrando, setCerrando] = useState(false);
  const [reprogramando, setReprogramando] = useState(false);
  const [cancelando, setCancelando] = useState(false);
  const [miembroAQuitar, setMiembroAQuitar] = useState(null);
  const [miembroAReemplazar, setMiembroAReemplazar] = useState(null);
  const [editandoCupo, setEditandoCupo] = useState(false);
  const [reabriendo, setReabriendo] = useState(false);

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
  const motivoSoloLectura = cancelada ? 'La mesa está cancelada.' : 'El acta ya está cerrada.';
  const motivoNoModificable = modificable ? null : 'Solo se puede cambiar una mesa programada.';
  const motivoNotaFinal = conNotaFinal ? 'Hay alumnos con nota final cargada.' : null;
  const motivoReprogramarOCancelar = motivoNoModificable ?? motivoNotaFinal;
  const motivoTribunal = soloLectura ? motivoSoloLectura : null;
  const edita = gestiona || role === 'director';
  const reabre = role === 'director' && mesa.status === 'CLOSED';
  const capacity = mesa.capacity ?? null;
  const sinCupo = capacity !== null && inscriptos >= capacity;
  const motivoEdicionTribunal = motivoNoModificable ?? (conNotaFinal ? 'Con notas cargadas no se puede modificar el tribunal.' : null);
  const motivoReabrir = conNotaFinal ? 'No se puede reabrir: hay notas cargadas.' : null;
  const motivoCierre = (soloLectura ? motivoSoloLectura : null) ?? (examenPendiente ? 'El acta se cierra después del examen.' : null);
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

  function quitarMiembroConfirmado() {
    quitarMiembro.mutate(miembroAQuitar.id, {
      onSuccess: () => {
        setMiembroAQuitar(null);
        toast.success('Miembro quitado del tribunal.');
      },
      onError: (e) => {
        setMiembroAQuitar(null);
        toast.error(mensajeErrorMesa(e));
      },
    });
  }

  function reemplazarMiembroElegido(replacementInstructorId) {
    reemplazarMiembro.mutate({ instructorId: miembroAReemplazar.id, replacementInstructorId }, {
      onSuccess: () => {
        setMiembroAReemplazar(null);
        toast.success('Miembro reemplazado.');
      },
      onError: (e) => toast.error(mensajeErrorMesa(e)),
    });
  }

  function guardarCupo(nuevoCupo) {
    cambiarCupo.mutate(nuevoCupo, {
      onSuccess: () => {
        setEditandoCupo(false);
        toast.success('Cupo actualizado.');
      },
      onError: (e) => toast.error(mensajeErrorMesa(e)),
    });
  }

  function reabrirConMotivo(motivo) {
    reabrir.mutate(motivo, {
      onSuccess: () => {
        setReabriendo(false);
        toast.success('Mesa reabierta.');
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
          <div className="flex flex-wrap items-center gap-2">
            <div className="font-heading text-size-22 font-bold text-ink">{capacity === null ? inscriptos : `${inscriptos} de ${capacity}`}</div>
            {sinCupo && <StatusPill tone="warning">Sin cupo</StatusPill>}
          </div>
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

      {edita && (
        <Card className="flex flex-col gap-3 p-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="font-heading text-size-16 font-semibold text-ink">Tribunal</div>
            <div className="flex flex-wrap gap-2">
              <DisabledReason reason={motivoNoModificable}>
                <Button variant="outline" size="sm" className="min-h-11 md:min-h-8" disabled={!modificable} onClick={() => setEditandoCupo(true)}>
                  Cupo
                </Button>
              </DisabledReason>
              {reabre && (
                <DisabledReason reason={motivoReabrir}>
                  <Button variant="outline" size="sm" className="min-h-11 md:min-h-8" disabled={conNotaFinal} onClick={() => setReabriendo(true)}>
                    Reabrir
                  </Button>
                </DisabledReason>
              )}
            </div>
          </div>
          <TribunalMembersList tribunal={mesa.tribunal} canEdit reason={motivoEdicionTribunal} onRemove={setMiembroAQuitar} onReplace={setMiembroAReemplazar} />
        </Card>
      )}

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
              <DisabledReason reason={motivoReprogramarOCancelar}>
                <Button variant="outline" size="sm" className="min-h-11 md:min-h-8" disabled={!modificable || conNotaFinal} onClick={() => setReprogramando(true)}>
                  Reprogramar
                </Button>
              </DisabledReason>
              <DisabledReason reason={motivoReprogramarOCancelar}>
                <Button variant="outline" size="sm" className="min-h-11 md:min-h-8 text-danger" disabled={!modificable || conNotaFinal} onClick={() => setCancelando(true)}>
                  Cancelar mesa
                </Button>
              </DisabledReason>
              <DisabledReason reason={motivoTribunal}>
                <Button variant="outline" size="sm" className="min-h-11 md:min-h-8" disabled={soloLectura} onClick={() => setModalTribunal(true)}>
                  Asignar tribunal
                </Button>
              </DisabledReason>
              <DisabledReason reason={motivoCierre}>
                <Button variant="primary" size="sm" className="min-h-11 md:min-h-8" disabled={soloLectura || cerrando || examenPendiente} onClick={() => setConfirmarCierre(true)}>
                  Cerrar acta
                </Button>
              </DisabledReason>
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

      {editandoCupo && (
        <CupoMesaDialog open onClose={() => setEditandoCupo(false)} enviando={cambiarCupo.isPending} capacity={capacity} inscriptos={inscriptos} onGuardar={guardarCupo} />
      )}
      {reabriendo && <ReabrirMesaDialog open onClose={() => setReabriendo(false)} enviando={reabrir.isPending} onConfirmar={reabrirConMotivo} />}
      <ReemplazarMiembroDialog
        key={miembroAReemplazar?.id ?? 'ninguno'}
        member={miembroAReemplazar}
        tribunalIds={(mesa.tribunal ?? []).map((t) => t.id)}
        enviando={reemplazarMiembro.isPending}
        onClose={() => setMiembroAReemplazar(null)}
        onReemplazar={reemplazarMiembroElegido}
      />
      <Dialog open={Boolean(miembroAQuitar)} onOpenChange={(open) => !open && setMiembroAQuitar(null)}>
        <DialogContent>
          <DialogHeader>
            <DialogTitle>{`¿Quitar a ${miembroAQuitar?.name ?? ''} del tribunal?`}</DialogTitle>
            <DialogDescription>Queda registrado en el historial de la mesa. Podés volver a agregarlo.</DialogDescription>
          </DialogHeader>
          <DialogFooter>
            <Button variant="outline" onClick={() => setMiembroAQuitar(null)} className="min-h-11 md:min-h-8">Cancelar</Button>
            <Button variant="primary" disabled={quitarMiembro.isPending} onClick={quitarMiembroConfirmado} className="min-h-11 md:min-h-8">Quitar</Button>
          </DialogFooter>
        </DialogContent>
      </Dialog>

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

export function PreceptorMesaExamen({ role = 'preceptor' }) {
  const basePath = useRoleBasePath();
  const [searchParams, setSearchParams] = useSearchParams();
  const segment = examBoardSegment(searchParams.get('status'));
  const query = searchParams.get('q') ?? '';
  const mesaId = searchParams.get('mesa');
  const { data: boards, isLoading, isError, error, refetch } = useMesas();
  const columns = useMemo(() => buildExamBoardListColumns(), []);
  const listPath = `${basePath}/mesas-de-examen`;

  function updateParams(changes) {
    const next = new URLSearchParams(searchParams);
    Object.entries(changes).forEach(([key, value]) => (value ? next.set(key, value) : next.delete(key)));
    setSearchParams(next, { replace: true });
  }

  const all = boards ?? [];
  const counts = countExamBoardsByStatus(all);
  const visible = filterExamBoards(all, segment, query);

  if (mesaId) {
    return (
      <PageContainer title="Mesas de examen" back={{ to: listPath, label: 'Volver a Mesas de examen' }}>
        <DetalleMesa key={mesaId} mesaId={mesaId} role={role} onBack={() => updateParams({ mesa: null })} />
      </PageContainer>
    );
  }

  const filteredEmpty = (
    <EmptyState
      variant="filtered"
      title="Ninguna mesa coincide"
      description="Probá con otra búsqueda o quitá los filtros."
      action={
        <Button variant="outline" onClick={() => updateParams({ q: null, status: null })} className="min-h-11 md:min-h-8">
          Limpiar filtros
        </Button>
      }
    />
  );
  const initialEmpty = <EmptyState title={EXAM_BOARD_EMPTY_TITLE[segment]} description="Cuando se agende un llamado, aparece acá." />;

  return (
    <PageContainer
      title="Mesas de examen"
      description={role === 'docente' ? 'Mesas en las que sos parte del tribunal.' : 'Llamados agendados, cerrados y cancelados.'}
      action={
        canCreateExamBoard(role) && (
          <Button asChild variant="primary" className="min-h-11 w-full md:min-h-8 md:w-auto">
            <Link to={`${listPath}/nuevo`}>
              <Plus aria-hidden="true" />
              Nuevo llamado
            </Link>
          </Button>
        )
      }
    >
      <KpiSegmentedGroup label="Filtrar por estado">
        {EXAM_BOARD_SEGMENTS.map(({ value, label }) => (
          <KpiFilterChip
            key={value}
            variant="segmented"
            label={label}
            count={boards ? counts[value] : '–'}
            pressed={segment === value}
            onClick={() => updateParams({ status: value === 'ALL' ? null : value })}
          />
        ))}
      </KpiSegmentedGroup>
      <div className="flex flex-col gap-3">
        <TableToolbar
          search={query}
          onSearchChange={(text) => updateParams({ q: text.trim() })}
          searchLabel="Buscar mesas"
          searchPlaceholder="Buscar por materia"
          activeFilters={query ? 1 : 0}
          onClearFilters={() => updateParams({ q: null })}
        />
        <DataTable
          columns={columns}
          data={visible}
          getRowId={(board) => String(board.id)}
          isLoading={isLoading}
          isError={isError}
          onRetry={refetch}
          errorMessage={error?.message ?? 'No pudimos cargar las mesas de examen'}
          minWidth={760}
          onRowClick={(board) => updateParams({ mesa: String(board.id) })}
          emptyState={query ? filteredEmpty : initialEmpty}
          filteredEmptyState={filteredEmpty}
        />
      </div>
    </PageContainer>
  );
}
