import { useMemo, useState } from 'react';
import { Clock, Send, UserPlus } from 'lucide-react';
import { RateLimitedError } from '@/api/client';
import { DataTable } from '@/components/table/DataTable';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { toast } from '@/components/ui/toast-store';
import { usePassRegistrantToProspect, useSetRegistrantAttendance } from '@/features/informative-sessions/hooks/useRegistrantActions';
import { useResendRegistrantEmailVerification } from '@/features/informative-sessions/hooks/useResendRegistrantEmailVerification';
import { describeMutationFailure } from '@/features/informative-sessions/lib/sessionErrors';
import { toTimeField } from '@/features/informative-sessions/lib/sessionSchedule';
import { formatDateTime } from '@/lib/billing';

const EMAIL_STATUS_OPTIONS = [
  { value: 'VERIFIED', label: 'Verificado' },
  { value: 'UNVERIFIED', label: 'Sin verificar' },
];
const RESEND_FAILED_MESSAGE = 'No pudimos enviar el enlace. Probá de nuevo.';

function isWaiting(registrant) {
  return Boolean(registrant.nextResendAt) && new Date(registrant.nextResendAt).getTime() > Date.now();
}

function ResendCell({ sessionId, registrant }) {
  const resend = useResendRegistrantEmailVerification(sessionId);
  const [justSent, setJustSent] = useState(false);

  function send() {
    resend.mutate(registrant.id, {
      onSuccess: () => {
        setJustSent(true);
        toast.success(`Enviamos el enlace a ${registrant.displayName}.`);
      },
      onError: (error) => {
        if (error instanceof RateLimitedError) {
          const retryAt = error.retryAfterSeconds ? new Date(Date.now() + error.retryAfterSeconds * 1000).toISOString() : null;
          toast.warning(retryAt ? `Ya se envió hace poco. Podés reenviarlo a las ${toTimeField(retryAt)}.` : 'Ya se envió hace poco. Probá de nuevo en unos minutos.');
          return;
        }
        toast.error(describeMutationFailure(error, RESEND_FAILED_MESSAGE));
      },
    });
  }

  if (isWaiting(registrant)) {
    return (
      <div className="flex flex-col items-end gap-0.5">
        <Button type="button" variant="outline" size="sm" className="max-md:h-11" disabled aria-label={`Reenviar enlace a ${registrant.displayName}, disponible a las ${toTimeField(registrant.nextResendAt)}`}>
          <Clock aria-hidden="true" />
          Disponible a las {toTimeField(registrant.nextResendAt)}
        </Button>
        {justSent && <span className="text-size-12 text-ink-soft">Enviado hace un momento</span>}
      </div>
    );
  }
  return (
    <div className="flex justify-end">
      <Button
        type="button"
        variant="outline"
        size="sm"
        className="max-md:h-11"
        loading={resend.isPending}
        aria-label={`Reenviar enlace de verificación a ${registrant.displayName}`}
        onClick={send}
      >
        {!resend.isPending && <Send aria-hidden="true" />}
        {resend.isPending ? 'Enviando…' : 'Reenviar enlace'}
      </Button>
    </div>
  );
}

function AttendanceCell({ sessionId, registrant }) {
  const attendance = useSetRegistrantAttendance(sessionId);
  const attended = attendance.isPending ? attendance.variables.attended : registrant.attended;

  function change(checked) {
    attendance.mutate(
      { registrantId: registrant.id, attended: checked === true },
      { onError: (error) => toast.error(describeMutationFailure(error, `No pudimos guardar la asistencia de ${registrant.displayName}. Probá de nuevo.`)) },
    );
  }

  return (
    <label className="inline-flex min-h-11 items-center gap-2 md:min-h-8">
      <Checkbox
        checked={attended}
        disabled={attendance.isPending}
        onCheckedChange={change}
        aria-label={`Asistió ${registrant.displayName}`}
      />
      <span className="text-ink-soft">Asistió</span>
    </label>
  );
}

function ProspectCell({ sessionId, registrant }) {
  const pass = usePassRegistrantToProspect(sessionId);
  if (registrant.isProspect) return <StatusPill tone="neutral">Ya es interesado</StatusPill>;

  function send() {
    pass.mutate(registrant.id, {
      onSuccess: () => toast.success(`${registrant.displayName} pasó a interesados.`),
      onError: (error) => toast.error(describeMutationFailure(error, `No pudimos pasar a interesado a ${registrant.displayName}. Probá de nuevo.`)),
    });
  }

  return (
    <Button
      type="button"
      variant="outline"
      size="sm"
      className="max-md:h-11"
      loading={pass.isPending}
      aria-label={`Pasar a interesado a ${registrant.displayName}`}
      onClick={send}
    >
      {!pass.isPending && <UserPlus aria-hidden="true" />}
      Pasar a interesado
    </Button>
  );
}

function buildColumns(sessionId, canResend, canRecordAttendance) {
  const columns = [
    {
      id: 'name',
      header: 'Nombre',
      accessorFn: (registrant) => registrant.displayName,
      meta: { cardTitle: true, filterable: true, filterType: 'text', filterTitle: 'nombre', headerClassName: 'min-w-[200px]' },
      cell: ({ row }) => <span className="font-bold text-ink">{row.original.displayName}</span>,
    },
    {
      id: 'email',
      header: 'Correo',
      accessorFn: (registrant) => registrant.email,
      meta: { filterable: true, filterType: 'text', filterTitle: 'correo' },
      cell: ({ row }) => <span className="text-ink-soft [overflow-wrap:anywhere]">{row.original.email}</span>,
    },
    {
      id: 'emailStatus',
      header: 'Estado del correo',
      accessorFn: (registrant) => (registrant.emailVerified ? 'VERIFIED' : 'UNVERIFIED'),
      enableSorting: false,
      meta: { filterable: true, filterOptions: EMAIL_STATUS_OPTIONS, filterTitle: 'estado del correo' },
      cell: ({ row }) =>
        row.original.emailVerified ? (
          <StatusPill tone="success">Verificado</StatusPill>
        ) : (
          <StatusPill tone="warning">Sin verificar</StatusPill>
        ),
    },
    {
      id: 'registeredAt',
      header: 'Inscripto el',
      accessorFn: (registrant) => registrant.registeredAt.slice(0, 10),
      sortingFn: (a, b) => a.original.registeredAt.localeCompare(b.original.registeredAt),
      meta: { filterable: true, filterType: 'range', rangeKind: 'date', filterTitle: 'fecha' },
      cell: ({ row }) => <span className="tabular-nums text-ink-soft">{formatDateTime(row.original.registeredAt)}</span>,
    },
  ];
  if (canRecordAttendance) {
    columns.push({
      id: 'attendance',
      header: 'Asistencia',
      enableSorting: false,
      cell: ({ row }) => <AttendanceCell sessionId={sessionId} registrant={row.original} />,
    });
  }
  columns.push({
    id: 'actions',
    header: '',
    enableSorting: false,
    meta: { align: 'right' },
    cell: ({ row }) => (
      <div className="flex flex-wrap items-center justify-end gap-2">
        {canResend && !row.original.emailVerified && <ResendCell sessionId={sessionId} registrant={row.original} />}
        <ProspectCell sessionId={sessionId} registrant={row.original} />
      </div>
    ),
  });
  return columns;
}

export function RegistrantsList({ sessionId, registrants, canResend = false, canRecordAttendance = false, emptyState }) {
  const columns = useMemo(
    () => buildColumns(sessionId, canResend, canRecordAttendance),
    [sessionId, canResend, canRecordAttendance],
  );
  return (
    <DataTable
      columns={columns}
      data={registrants}
      getRowId={(registrant) => String(registrant.id)}
      initialSorting={[{ id: 'registeredAt', desc: false }]}
      minWidth={760}
      caption="Inscriptos de la reunión"
      emptyState={emptyState}
      filteredEmptyState={emptyState}
    />
  );
}
