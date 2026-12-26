import { useMemo, useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { StatusPill } from '@/components/StatusPill';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { ModalMotivo } from '@/components/ModalMotivo';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogFooter } from '@/components/ui/dialog';
import { DebtBlockExceptionsSection, RefundsSection, StudentBillingRecipientSection, StudentDiscountsSection } from '@/features/billing';
import { useMyModules } from '@/hooks/useMyModules';
import {
  useInscripcionesACarrera,
  useInscripcionesACurso,
  useEstadoMatriculaDeInscripcion,
  useHabilitacionesDeMatricula,
  useOtorgarHabilitacion,
  useRevocarHabilitacion,
} from '@/features/identity/hooks/useMatriculaAlumno';
import { PaymentStandingPills } from '@/features/identity/components/PaymentStandingPills';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { Textarea } from '@/components/ui/textarea';
import { MirrorExternalPayerCard, PaidExternallyPill } from '@/features/identity/components/MirrorExternalPayerCard';

const ESTADO_MATRICULA = {
  NOT_ISSUED: { label: 'Todavía no emitida', tone: 'neutral' },
  PENDING: { label: 'Pendiente de pago', tone: 'warning' },
  IN_REVIEW: { label: 'Comprobante en revisión', tone: 'accent' },
  PAID: { label: 'Paga', tone: 'success' },
  EXEMPTED: { label: 'Habilitado sin pagar', tone: 'accent' },
};

const MIN_MOTIVO = 10;

function formatearFecha(valor) {
  if (!valor) return '—';
  const [anio, mes, dia] = String(valor).slice(0, 10).split('-');
  return `${dia}/${mes}/${anio}`;
}

function HabilitarDialog({ obligacion, programEnrollmentId, onClose }) {
  const otorgar = useOtorgarHabilitacion(programEnrollmentId);
  const [motivo, setMotivo] = useState('');
  const motivoValido = motivo.trim().length >= MIN_MOTIVO;

  async function handleSubmit(e) {
    e.preventDefault();
    if (!motivoValido) return;
    try {
      const result = await otorgar.mutateAsync({ templateId: obligacion.templateId, slot: obligacion.slot, reason: motivo.trim() });
      toast.success(result?.authorizationRequestId != null ? 'Pedido enviado al ADMIN para su aprobación.' : 'Habilitación registrada.');
      onClose();
    } catch {
      toast.error('No se pudo registrar la habilitación.');
    }
  }

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="sm:max-w-md">
        <DialogHeader>
          <DialogTitle>Permitir inscripción sin matrícula paga</DialogTitle>
        </DialogHeader>
        <form onSubmit={handleSubmit} className="flex flex-col gap-3">
          <p className="text-size-13 text-ink-soft">
            El alumno va a poder inscribirse a materias, mesas y pedir certificados sin tener paga la matrícula. La deuda se
            mantiene: la factura sigue pendiente hasta que se pague. La habilitación dura hasta que la revoques.
          </p>
          <div className="flex flex-col gap-1">
            <label htmlFor="habilitacion-motivo" className="text-size-11 font-bold uppercase tracking-widest text-ink-faint">Motivo</label>
            <Textarea
              id="habilitacion-motivo"
              value={motivo}
              onChange={(e) => setMotivo(e.target.value)}
              maxLength={1000}
              rows={3}
            />
            <p className="text-size-12 text-ink-faint">
              {motivo.trim().length}/{MIN_MOTIVO} caracteres como mínimo
            </p>
          </div>
          <DialogFooter>
            <Button type="button" variant="outline" onClick={onClose}>Cancelar</Button>
            <Button type="submit" variant="primary" loading={otorgar.isPending} disabled={!motivoValido}>Registrar habilitación</Button>
          </DialogFooter>
        </form>
      </DialogContent>
    </Dialog>
  );
}

function MatriculaDeInscripcion({ inscripcion }) {
  const { data: obligaciones, isLoading, isError, error, refetch } = useEstadoMatriculaDeInscripcion(inscripcion.id);
  const { data: habilitaciones } = useHabilitacionesDeMatricula(inscripcion.id);
  const revocar = useRevocarHabilitacion(inscripcion.id);
  const [aHabilitar, setAHabilitar] = useState(null);
  const [aRevocar, setARevocar] = useState(null);
  const [errorRevocar, setErrorRevocar] = useState('');

  async function handleRevocar(notes) {
    try {
      const result = await revocar.mutateAsync({ exemptionId: aRevocar.id, notes });
      toast.success(result?.authorizationRequestId != null ? 'Pedido enviado al ADMIN para su aprobación.' : 'Habilitación revocada.');
      setARevocar(null);
      setErrorRevocar('');
      return true;
    } catch (error) {
      setErrorRevocar(error?.message ?? 'No se pudo revocar la habilitación.');
      return false;
    }
  }

  return (
    <div className="flex flex-col gap-3">
      <h3 className="text-size-11 font-bold uppercase tracking-widest text-ink-faint">
        Matrícula — {inscripcion.programName ?? `Carrera ${inscripcion.programId}`}
      </h3>
      {isLoading ? (
        <Skeleton rows={2} />
      ) : isError ? (
        <LoadErrorState bare error={error} onRetry={refetch} resource="la matrícula" />
      ) : !obligaciones?.length ? (
        <EmptyState title="Sin matrícula configurada" description="La carrera no tiene un año lectivo con matrícula para este período." />
      ) : (
        <div className="overflow-x-auto">
          <Table className="w-full min-w-[480px] text-left text-size-13">
            <TableHeader>
              <TableRow className="text-size-11 uppercase tracking-widest text-ink-faint">
                <TableHead className="py-2 pr-3 font-bold">Matrícula</TableHead>
                <TableHead className="py-2 pr-3 font-bold">Estado</TableHead>
                <TableHead className="py-2 pr-3 font-bold">Vence</TableHead>
                <TableHead className="py-2 font-bold" />
              </TableRow>
            </TableHeader>
            <TableBody>
              {obligaciones.map((o) => {
                const estado = ESTADO_MATRICULA[o.status] ?? { label: o.status, tone: 'neutral' };
                return (
                  <TableRow key={`${o.templateId}-${o.slot}`}>
                    <TableCell className="py-2 pr-3 text-ink">Matrícula {o.slot} del año</TableCell>
                    <TableCell className="py-2 pr-3"><StatusPill tone={estado.tone}>{estado.label}</StatusPill></TableCell>
                    <TableCell className="py-2 pr-3 text-ink-soft">{formatearFecha(o.dueDate)}</TableCell>
                    <TableCell className="py-2 text-right">
                      {!o.satisfied && (
                        <Button variant="outline" size="sm" onClick={() => setAHabilitar(o)} aria-label={`Permitir inscripción sin matrícula ${o.slot}`}>
                          Permitir inscripción sin matrícula
                        </Button>
                      )}
                    </TableCell>
                  </TableRow>
                );
              })}
            </TableBody>
          </Table>
        </div>
      )}

      {habilitaciones?.length > 0 && (
        <div className="flex flex-col gap-2">
          <h4 className="text-size-11 font-bold uppercase tracking-widest text-ink-faint">Habilitaciones</h4>
          {habilitaciones.map((h) => (
            <div key={h.id} className="flex flex-wrap items-start justify-between gap-2 rounded-control px-4 py-3 hover:bg-neutral-bg/60">
              <div className="min-w-0">
                <p className="text-size-13 text-ink">{h.reason}</p>
                <p className="text-size-12 text-ink-faint">
                  Otorgada por {h.grantedByName} el {formatearFecha(h.grantedAt)}
                  {h.revokedAt ? ` · Revocada por ${h.revokedByName} el ${formatearFecha(h.revokedAt)}` : ''}
                </p>
              </div>
              {h.active ? (
                <Button variant="outline" size="sm" onClick={() => setARevocar(h)} aria-label={`Revocar habilitación de matrícula ${h.slot}`}>
                  Revocar
                </Button>
              ) : (
                <StatusPill tone="neutral">Revocada</StatusPill>
              )}
            </div>
          ))}
        </div>
      )}

      <ModalMotivo
        open={aRevocar !== null}
        onClose={() => {
          setARevocar(null);
          setErrorRevocar('');
        }}
        onConfirmar={handleRevocar}
        confirmando={revocar.isPending}
        requerido
        showCounter
        titulo="¿Revocar la habilitación de matrícula?"
        descripcion="El alumno vuelve a deber la matrícula. Si no sos ADMIN, queda como pedido para que lo apruebe."
        placeholder="Motivo de la revocación"
        confirmarLabel="Revocar"
        mensajeRequerido="El motivo es obligatorio."
        errorMessage={errorRevocar}
      />

      {aHabilitar && (
        <HabilitarDialog obligacion={aHabilitar} programEnrollmentId={inscripcion.id} onClose={() => setAHabilitar(null)} />
      )}
    </div>
  );
}

const ACTIVE_PROGRAM_STATUSES = ['ENROLLED', 'PAUSED'];
const ENROLLMENT_STATUS_LABELS = {
  PAUSED: 'pausada',
  WITHDRAWN: 'baja',
  COMPLETED: 'finalizada',
  GRADUATED: 'egresada',
};

function buildEnrollmentOptions(programs, courses) {
  const programOptions = (programs ?? []).map((enrollment) => ({
    key: `program-${enrollment.id}`,
    kind: 'program',
    id: enrollment.id,
    name: enrollment.programName ?? `Carrera ${enrollment.programId}`,
    typeLabel: 'carrera',
    status: enrollment.status,
    active: ACTIVE_PROGRAM_STATUSES.includes(enrollment.status),
    raw: enrollment,
  }));
  const courseOptions = (courses ?? []).map((enrollment) => ({
    key: `course-${enrollment.id}`,
    kind: 'course',
    id: enrollment.id,
    name: enrollment.courseName ?? `Curso ${enrollment.courseId}`,
    typeLabel: 'curso',
    status: enrollment.status,
    active: !['WITHDRAWN', 'COMPLETED'].includes(enrollment.status),
    raw: enrollment,
  }));
  return [...programOptions, ...courseOptions].sort((a, b) => Number(b.active) - Number(a.active));
}

function optionLabel(option) {
  const suffix = option.active ? '' : ENROLLMENT_STATUS_LABELS[option.status] ? ` (${ENROLLMENT_STATUS_LABELS[option.status]})` : '';
  return `${option.name} · ${option.typeLabel}${suffix}`;
}

function EnrollmentSelector({ options, value, onChange }) {
  if (options.length === 1) {
    return (
      <p className="text-size-13 text-ink-soft">
        Inscripción: <span className="font-semibold text-ink">{optionLabel(options[0])}</span>
      </p>
    );
  }
  return (
    <div className="flex flex-wrap items-center gap-3">
      <Label htmlFor="financial-enrollment" className="text-size-13 font-semibold">Inscripción</Label>
      <Select value={value} onValueChange={onChange}>
        <SelectTrigger id="financial-enrollment" className="h-10 min-w-64">
          <SelectValue />
        </SelectTrigger>
        <SelectContent>
          {options.map((option) => (
            <SelectItem key={option.key} value={option.key}>{optionLabel(option)}</SelectItem>
          ))}
        </SelectContent>
      </Select>
    </div>
  );
}

function EnrollmentFinance({ studentId, roleBase }) {
  const programs = useInscripcionesACarrera(studentId);
  const courses = useInscripcionesACurso(studentId);
  const [selectedKey, setSelectedKey] = useState(null);
  const { billingMode } = useMyModules();
  const options = useMemo(() => buildEnrollmentOptions(programs.data, courses.data), [programs.data, courses.data]);

  if (programs.isLoading || courses.isLoading) {
    return <Skeleton rows={3} />;
  }
  const failed = programs.isError ? programs : courses.isError ? courses : null;
  if (failed) {
    return <LoadErrorState error={failed.error} resource="las inscripciones" onRetry={() => failed.refetch()} />;
  }
  if (!options.length) {
    return <Card className="p-6"><EmptyState title="Sin inscripciones" description="El alumno todavía no tiene una carrera ni un curso." /></Card>;
  }
  const selected = options.find((option) => option.key === selectedKey) ?? options[0];

  return (
    <>
      <EnrollmentSelector options={options} value={selected.key} onChange={setSelectedKey} />
      {billingMode === 'FULL' && selected.kind === 'program' && selected.active && <MatriculaDeInscripcion inscripcion={selected.raw} />}
      <StudentDiscountsSection key={selected.key} studentId={studentId} enrollment={{ kind: selected.kind, id: selected.id }} roleBase={roleBase} />
    </>
  );
}

function DebtBlockExceptionsPanel({ studentId, roleBase }) {
  const { billingMode } = useMyModules();
  if (billingMode !== 'FULL') return null;
  return <DebtBlockExceptionsSection studentId={studentId} roleBase={roleBase} />;
}

export function FinancieroTab({ studentId, student, puedeHabilitar = false, roleBase }) {
  const { billingMode, isLoading } = useMyModules();
  if (isLoading) {
    return <Skeleton rows={3} />;
  }
  if (!puedeHabilitar) {
    return (
      <div className="flex flex-col gap-4">
        <section aria-label="Situación de pago" className="flex flex-col gap-1.5 rounded-card border border-border p-4">
          <h3 className="text-size-12 font-bold uppercase tracking-widest text-ink-faint">Situación de pago</h3>
          <div className="flex flex-wrap items-center gap-2">
            <PaymentStandingPills studentId={studentId} />
            <PaidExternallyPill studentId={studentId} />
          </div>
        </section>
        <div className="flex min-h-[120px] items-center justify-center text-size-13 text-ink-faint">Disponible próximamente</div>
      </div>
    );
  }
  if (billingMode === 'OFF') {
    return (
      <div className="flex flex-col gap-4">
        <MirrorExternalPayerCard studentId={studentId} roleBase={roleBase} />
      </div>
    );
  }
  return (
    <div className="flex flex-col gap-6">
      <MirrorExternalPayerCard studentId={studentId} roleBase={roleBase} />
      <StudentBillingRecipientSection studentId={studentId} student={student} />
      <EnrollmentFinance studentId={studentId} roleBase={roleBase} />
      <DebtBlockExceptionsPanel studentId={studentId} roleBase={roleBase} />
      <RefundsSection studentId={studentId} />
    </div>
  );
}
