import { useState } from 'react';
import { CheckCircle2, CircleHelp, Clock, Flag, Star, UserX, XCircle, BookOpen } from 'lucide-react';
import { useNavigate, useParams } from 'react-router-dom';
import { Notice } from '@/components/Notice';
import { Card } from '@/components/Card';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { DataTable } from '@/components/table/DataTable';
import { useMiInscripcion, useDarmeDeBajaDeMateria } from '@/features/enrollment';
import { useNotasDeMateria, EvaluationDatesSection, GradeProjectionCard } from '@/features/evaluation';
import { COLUMNAS_NOTAS, TIPO_NOTA_LABEL, mapearNotasAColumnas } from '@/lib/notas';
import { SeccionAsistencia } from '@/features/attendance';

const ESTADOS_EN_CURSADA = new Set(['ENROLLED', 'IN_PROGRESS']);

const BADGE_ESTADO = {
  REGULAR: { label: 'Cursada regular', tone: 'success', Icon: Flag },
  IN_PROGRESS: { label: 'En curso', tone: 'accent', Icon: Clock },
  WAITLISTED: { label: 'En lista de espera', tone: 'warning', Icon: Clock },
  WAITLIST_EXPIRED: { label: 'Lista de espera vencida', tone: 'neutral', Icon: XCircle },
  APPROVAL_PENDING: { label: 'Promocionada · falta aprobar', tone: 'warning', Icon: Flag },
  ENROLLED: { label: 'Inscripto', tone: 'accent', Icon: CheckCircle2 },
  APPROVED: { label: 'Aprobada', tone: 'success', Icon: CheckCircle2 },
  FAILED: { label: 'Desaprobada', tone: 'danger', Icon: XCircle },
  WITHDRAWN: { label: 'De baja', tone: 'neutral', Icon: UserX },
};

const GRADE_COLUMNS = [
  {
    id: 'evaluation',
    header: 'Evaluación',
    accessorFn: (grade) => grade.label,
    cell: ({ row }) => row.original.label,
    meta: { cardTitle: true },
    enableSorting: false,
  },
  {
    id: 'score',
    header: 'Nota',
    accessorFn: (grade) => grade.value,
    cell: ({ row }) => <span className="font-heading text-size-16 font-bold tabular-nums text-ink">{row.original.value}</span>,
    meta: { align: 'right' },
    enableSorting: false,
  },
];

const ESTADO_DESCONOCIDO = { label: 'Estado desconocido', tone: 'neutral', Icon: CircleHelp };

export function AlumnoMateriaDetalle() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [modalBajaAbierto, setModalBajaAbierto] = useState(false);

  const {
    data: inscripcion,
    isLoading: cargandoInscripcion,
    isError: inscripcionFallo,
    error: errorInscripcion,
    refetch: recargarInscripcion,
  } = useMiInscripcion(id);
  const { data: notas, isLoading: cargandoNotas, isError: notasFallaron, refetch: recargarNotas } = useNotasDeMateria(id);
  const darseDeBaja = useDarmeDeBajaDeMateria();

  if (cargandoInscripcion) {
    return (
      <PageContainer>
        <Skeleton className="h-9 w-72" />
        <Skeleton className="h-28" />
        <Skeleton className="h-32" />
        <Skeleton className="h-40" />
      </PageContainer>
    );
  }

  if (inscripcionFallo) {
    return (
      <PageContainer>
        <LoadErrorState
          error={errorInscripcion}
          onRetry={recargarInscripcion}
          resource="la materia"
          distinguishForbidden
          backTo="/alumno/mis-carreras"
          backLabel="Mis carreras"
        />
      </PageContainer>
    );
  }

  if (!inscripcion) {
    return (
      <PageContainer>
        <Card className="flex flex-1 flex-col p-12">
          <EmptyState
            icon={BookOpen}
            title="Materia no encontrada"
            description="Puede que ya no esté disponible."
            action={
              <Button variant="outline" className="h-11" onClick={() => navigate('/alumno/mis-carreras')}>
                Volver a Mis carreras
              </Button>
            }
          />
        </Card>
      </PageContainer>
    );
  }

  const badge = BADGE_ESTADO[inscripcion.status] ?? ESTADO_DESCONOCIDO;
  const enCursada = ESTADOS_EN_CURSADA.has(inscripcion.status);
  const { columnas, extras } = mapearNotasAColumnas(notas);
  const emptyGrades = <EmptyState title="Todavía no hay notas cargadas." />;
  const gradeRows = COLUMNAS_NOTAS.filter((columna) => columnas[columna.key] != null).map((columna) => ({
    key: columna.key,
    label: columna.label,
    value: columnas[columna.key],
  }));

  function openWithdrawDialog() {
    darseDeBaja.reset();
    setModalBajaAbierto(true);
  }

  function changeWithdrawDialog(open) {
    darseDeBaja.reset();
    setModalBajaAbierto(open);
  }

  async function confirmarBaja() {
    try {
      await darseDeBaja.mutateAsync(id);
    } catch {
      return;
    }
    setModalBajaAbierto(false);
    navigate('/alumno/mis-carreras');
  }

  return (
    <PageContainer
      title={inscripcion.subjectName}
      description={
        <span className="flex flex-col gap-1.5">
          <span className="flex flex-wrap items-center gap-2">
            <StatusPill tone={badge.tone} icon={badge.Icon}>
              {badge.label}
            </StatusPill>
          </span>
          <span>
            {inscripcion.subjectCode && `Código ${inscripcion.subjectCode} · `}
            {inscripcion.sectionName}
            {inscripcion.curricularYear ? ` · ${inscripcion.curricularYear}° año` : ''}
          </span>
        </span>
      }
      action={
        enCursada && (
          <Button variant="destructive" className="h-11 px-4" onClick={openWithdrawDialog}>
            Darme de baja
          </Button>
        )
      }
    >
      <Card className="grid grid-cols-1 gap-4 p-5 sm:grid-cols-3" aria-label="Datos de la comisión" role="region">
        <div>
          <div className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">Profesor</div>
          <div className="mt-1 text-size-13-5 font-semibold text-ink">{inscripcion.instructorTitular ?? 'A confirmar'}</div>
        </div>
        <div>
          <div className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">Adjunto</div>
          <div className="mt-1 text-size-13-5 font-semibold text-ink">{inscripcion.instructorAdjunto ?? '—'}</div>
        </div>
        <div>
          <div className="text-size-12 font-semibold uppercase tracking-wide text-ink-faint">Horarios</div>
          <div className="mt-1 text-size-13-5 font-semibold text-ink">{inscripcion.schedule ?? 'A confirmar'}</div>
        </div>
      </Card>

      <SeccionAsistencia sectionEnrollmentId={id} />

      <EvaluationDatesSection sectionEnrollmentId={id} />

      {enCursada && <GradeProjectionCard sectionEnrollmentId={id} />}

      <Card className="flex flex-col gap-4 p-5">
        <h2 className="flex items-center gap-2 font-heading text-size-15 font-semibold text-ink">
          <Star className="h-4 w-4 text-primary" aria-hidden="true" />
          Notas
        </h2>
        {cargandoNotas ? (
          <Skeleton className="h-16" />
        ) : notasFallaron ? (
          <LoadErrorState onRetry={recargarNotas} resource="las notas" bare />
        ) : (
          <>
            {gradeRows.length > 0 ? (
              <DataTable
                columns={GRADE_COLUMNS}
                data={gradeRows}
                getRowId={(grade) => grade.key}
                caption="Notas de la materia"
                minWidth={0}
                emptyState={emptyGrades}
              />
            ) : (
              emptyGrades
            )}
            {extras.length > 0 && (
              <div className="mt-3 text-size-12 text-ink-faint">
                Notas adicionales: {extras.map((g) => `${TIPO_NOTA_LABEL[g.type] ?? 'Nota'} ${g.sequenceNumber ?? ''}: ${g.score ?? '—'}`).join(' · ')}
              </div>
            )}
          </>
        )}
      </Card>

      <ConfirmActionDialog
        open={modalBajaAbierto}
        onOpenChange={changeWithdrawDialog}
        title="¿Dar de baja esta materia?"
        description={`Vas a perder tu lugar en ${inscripcion.sectionName}. Si querés volver a cursarla vas a tener que inscribirte de nuevo.`}
        confirmLabel="Sí, darme de baja"
        pending={darseDeBaja.isPending}
        onConfirm={confirmarBaja}
      >
        {darseDeBaja.isError && (
          <Notice tone="danger" role="alert">
            No pudimos procesar la baja. Probá de nuevo.
          </Notice>
        )}
      </ConfirmActionDialog>
    </PageContainer>
  );
}
