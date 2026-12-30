import { useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { toast } from '@/components/ui/toast-store';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { StatCard } from '@/components/StatCard';
import { StatusPill } from '@/components/StatusPill';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { ModalMotivo } from '@/components/ModalMotivo';
import { ModalAprobacion } from '@/components/director/ModalAprobacion';
import { UnavailableRequestState } from '@/components/director/UnavailableRequestState';
import { useEgreso, useAprobarEgreso, useRechazarEgreso } from '@/features/graduation/hooks/useGraduation';
import { useProgresoStaff } from '@/features/enrollment';
import { useAsistenciaPorMateria } from '@/features/attendance';
import { useEstadoDePago } from '@/features/billing';
import { formatearFecha } from '@/lib/comisiones';
import { ESTADO_TRAMITE_LABEL, decisionErrorMessage, isAlreadyDecided, MIN_REJECTION_REASON_LENGTH } from '@/lib/aprobaciones';

const ESTADO_PAGO_LABEL = {
  AL_DIA: { label: 'Al día', tone: 'success' },
  MOROSO: { label: 'Moroso', tone: 'danger' },
  SIN_INFORMACION: { label: 'Sin información', tone: 'neutral' },
};

const GRADUATIONS_TRAY = '/director/aprobaciones/egresos';

export function DirectorEgresoDetalle() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { data: egreso, isLoading: cargandoEgreso, isError, error, refetch } = useEgreso(id);
  const { data: progreso, isLoading: cargandoProgreso, isError: progresoFailed, refetch: refetchProgreso } = useProgresoStaff(egreso?.programEnrollmentId);
  const { data: asistencia, isLoading: cargandoAsistencia } = useAsistenciaPorMateria(egreso?.programEnrollmentId);
  const { data: pago } = useEstadoDePago(egreso?.studentId);
  const aprobar = useAprobarEgreso(id);
  const rechazar = useRechazarEgreso(id);
  const [modalRechazo, setModalRechazo] = useState(false);
  const [modalAprobacion, setModalAprobacion] = useState(false);
  const [decisionError, setDecisionError] = useState(null);

  if (isError) {
    return <UnavailableRequestState error={error} backTo={GRADUATIONS_TRAY} backLabel="Egresos" onRetry={refetch} />;
  }

  if (cargandoEgreso || !egreso) {
    return (
      <PageContainer>
        <Skeleton className="h-10 w-64" />
        <Skeleton className="h-40" />
      </PageContainer>
    );
  }

  const soloLectura = egreso.status === 'APPROVED' || egreso.status === 'REJECTED';
  const esperandoVerificacion = egreso.status === 'REQUESTED';
  const pillEstadoTramite = ESTADO_TRAMITE_LABEL[egreso.status] ?? { label: egreso.status, tone: 'warning' };
  const pillPago = pago ? (ESTADO_PAGO_LABEL[pago.standing] ?? { label: pago.standing, tone: 'neutral' }) : null;
  const missingMandatorySubjects = progreso?.obligatoriasPendientes ?? [];
  const usesCredits = progreso?.usesCredits !== false;
  const meetsRequirements = !progresoFailed && progreso?.elegibleParaCompletar !== false;
  const deciding = aprobar.isPending || rechazar.isPending;

  function handleDecisionError(failure) {
    setDecisionError(decisionErrorMessage(failure));
    toast.error(decisionErrorMessage(failure));
    if (isAlreadyDecided(failure)) {
      setModalRechazo(false);
      setModalAprobacion(false);
    }
  }

  async function confirmarAprobar() {
    setDecisionError(null);
    try {
      await aprobar.mutateAsync();
      setModalAprobacion(false);
      toast.success('Egreso aprobado');
      navigate(GRADUATIONS_TRAY);
      return true;
    } catch (failure) {
      handleDecisionError(failure);
      return false;
    }
  }

  async function confirmarRechazar(motivo) {
    try {
      setDecisionError(null);
      await rechazar.mutateAsync(motivo);
      setModalRechazo(false);
      toast.success('Egreso rechazado');
      navigate(GRADUATIONS_TRAY);
      return true;
    } catch (failure) {
      handleDecisionError(failure);
      return false;
    }
  }

  const studentPath = egreso.studentId ? `/director/alumnos/${egreso.studentId}` : undefined;
  const academicPath = studentPath && `${studentPath}?view=academico`;
  const billingPath = studentPath && `${studentPath}?view=financiero`;

  return (
    <PageContainer
      back={{ to: GRADUATIONS_TRAY, label: 'Egresos' }}
      title={egreso.studentName}
      description={
        <span className="flex flex-col items-start gap-1.5">
          <span>{egreso.programName} · Solicitado {formatearFecha(egreso.requestedAt) ?? '—'}</span>
          {soloLectura && <StatusPill tone={pillEstadoTramite.tone}>{pillEstadoTramite.label}</StatusPill>}
          {esperandoVerificacion && <StatusPill tone="neutral">Esperando verificación de deuda</StatusPill>}
        </span>
      }
    >
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-4">
        {usesCredits && (
          <StatCard label="Créditos" to={academicPath}>
            <div className="font-heading text-size-22 font-bold text-ink">
              {cargandoProgreso ? '—' : `${progreso?.creditosAcumulados ?? 0} / ${progreso?.creditosRequeridos ?? 0}`}
            </div>
          </StatCard>
        )}
        <StatCard label="Promedio general" to={academicPath}>
          <div className="font-heading text-size-22 font-bold text-ink">
            {cargandoProgreso || progreso?.promedioGeneral == null ? '—' : progreso.promedioGeneral.toFixed(2)}
          </div>
        </StatCard>
        <StatCard label="Materias obligatorias pendientes" to={academicPath}>
          <div className="font-heading text-size-22 font-bold text-ink">
            {cargandoProgreso ? '—' : missingMandatorySubjects.length}
          </div>
        </StatCard>
        <StatCard label="Estado de facturación" to={pillPago ? billingPath : undefined}>
          <div className="mt-1">
            {pillPago ? <StatusPill tone={pillPago.tone}>{pillPago.label}</StatusPill> : <span className="text-size-14 text-ink-faint">—</span>}
          </div>
        </StatCard>
      </div>

      {missingMandatorySubjects.length > 0 && (
        <Card className="flex flex-col gap-2 p-4">
          <div className="font-heading text-size-16 font-semibold text-ink">Obligatorias que faltan</div>
          <ul className="flex flex-col gap-1">
            {missingMandatorySubjects.map((subjectName) => (
              <li key={subjectName} className="rounded-card px-3 py-1.5 text-size-13-5 text-ink">{subjectName}</li>
            ))}
          </ul>
        </Card>
      )}

      <Card className="flex flex-col gap-3 p-4">
        <div className="font-heading text-size-16 font-semibold text-ink">Asistencia por materia</div>
        {cargandoAsistencia ? (
          <Skeleton className="h-24" />
        ) : (asistencia ?? []).length === 0 ? (
          <div className="text-size-14 text-ink-faint">Sin cursadas registradas.</div>
        ) : (
          <div className="flex flex-col gap-1">
            {asistencia.map((a) => (
              <div key={a.subjectName} className="flex items-center justify-between rounded-card px-3 py-2 hover:bg-accent-soft">
                <div className="text-size-13-5 text-ink">{a.subjectName}</div>
                <div className="text-size-13-5 font-semibold text-ink">
                  {a.attendancePercent == null ? '—' : `${Math.round(a.attendancePercent)}%`}
                </div>
              </div>
            ))}
          </div>
        )}
      </Card>

      {esperandoVerificacion && (
        <div role="status" className="text-size-13 font-semibold text-ink-faint">
          El Administrativo todavía tiene que verificar la deuda del alumno. Cuando lo haga, vas a poder aprobar o rechazar el egreso.
        </div>
      )}

      {!soloLectura && !esperandoVerificacion && (
        <div className="flex flex-col items-end gap-2">
          {progresoFailed && (
            <div role="alert" className="flex items-center gap-2 text-size-13 font-semibold text-danger">
              No pudimos verificar los requisitos del plan, por eso no se puede aprobar.
              <Button size="sm" variant="outline" onClick={() => refetchProgreso()}>Reintentar</Button>
            </div>
          )}
          {!progresoFailed && !meetsRequirements && (
            <div role="alert" className="text-size-13 font-semibold text-danger">
              No se puede aprobar: el alumno todavía no cumple los requisitos del plan para egresar.
            </div>
          )}
          {decisionError && <div role="alert" className="text-size-13 font-semibold text-danger">{decisionError}</div>}
          <div className="flex justify-end gap-2">
            <Button variant="outline" disabled={deciding} onClick={() => setModalRechazo(true)}>Rechazar</Button>
            <Button
              variant="primary"
              disabled={deciding || cargandoProgreso || !meetsRequirements}
              onClick={() => setModalAprobacion(true)}
            >
              Aprobar egreso
            </Button>
          </div>
        </div>
      )}

      {soloLectura && egreso.status === 'REJECTED' && egreso.rejectionReason && (
        <div className="text-size-13 font-semibold text-danger">Motivo del rechazo: &ldquo;{egreso.rejectionReason}&rdquo;</div>
      )}

      <ModalAprobacion
        open={modalAprobacion}
        onClose={() => setModalAprobacion(false)}
        confirmando={aprobar.isPending}
        titulo="Aprobar egreso"
        onConfirmar={confirmarAprobar}
        resumen={
          <>
            <div className="font-semibold">{egreso.studentName}</div>
            <div>{egreso.programName}</div>
            {usesCredits && <div>Créditos: {progreso?.creditosAcumulados ?? 0} / {progreso?.creditosRequeridos ?? 0}</div>}
          </>
        }
      />

      <ModalMotivo
        open={modalRechazo}
        onClose={() => setModalRechazo(false)}
        confirmando={rechazar.isPending}
        requerido
        minLength={MIN_REJECTION_REASON_LENGTH}
        titulo="Rechazar egreso"
        onConfirmar={confirmarRechazar}
      />
    </PageContainer>
  );
}
