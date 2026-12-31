import { useMemo, useState } from 'react';
import { useParams } from 'react-router-dom';
import { Download, Info, Mail, TriangleAlert, Users } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { InfoTip } from '@/components/InfoTip';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { toast } from '@/components/ui/toast-store';
import { TableToolbar } from '@/components/table/TableToolbar';
import { RegistrantsList } from '@/features/informative-sessions/components/RegistrantsList';
import { SessionSummary } from '@/features/informative-sessions/components/SessionSummary';
import { useManagedInformativeSessions } from '@/features/informative-sessions/hooks/useManagedInformativeSessions';
import { downloadSessionRegistrantsCsv, useSessionRegistrants } from '@/features/informative-sessions/hooks/useSessionRegistrants';
import { describeSchedule } from '@/features/informative-sessions/lib/sessionSchedule';
import { useCatalogPrograms } from '@/hooks/useCatalogo';

const EXPORT_FAILED_MESSAGE = 'No pudimos descargar el CSV. Probá de nuevo.';

function normalizeText(value) {
  return String(value ?? '').normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase();
}

function hasStarted(session) {
  return session?.status === 'SCHEDULED' && new Date(session.scheduledAt).getTime() <= Date.now();
}

function LoadingState() {
  return (
    <div className="flex flex-col gap-3" aria-busy="true">
      <span className="sr-only">Cargando inscriptos</span>
      {[0, 1, 2, 3, 4].map((row) => (
        <Skeleton key={row} className="h-12" />
      ))}
    </div>
  );
}

function CancelledNotice({ session }) {
  const reason = session.cancellationReason;
  return (
    <Notice tone="warning" icon={TriangleAlert} role="status" title="Reunión cancelada">
      {reason ? `Motivo: «${reason}»` : 'Sin motivo registrado.'} No se registra asistencia.
    </Notice>
  );
}

function EmailNotice({ session, canResend, list }) {
  if (session.status === 'CANCELLED') return null;
  if (!canResend) {
    return (
      <Notice tone="neutral" icon={Info} role="status" title="La reunión ya se realizó">
        El reenvío del enlace está disponible solo en reuniones próximas.
      </Notice>
    );
  }
  const unverified = list.filter((registrant) => !registrant.emailVerified).length;
  if (unverified === 0) return null;
  return (
    <Notice tone="accent" icon={Mail} role="status">
      {unverified} de {list.length} inscriptos no verificaron su correo.
    </Notice>
  );
}

export function InformativeSessionRegistrants() {
  const { sessionId } = useParams();
  const id = Number(sessionId);
  const sessions = useManagedInformativeSessions();
  const registrants = useSessionRegistrants(id);
  const { data: programs } = useCatalogPrograms();
  const [search, setSearch] = useState('');
  const [exporting, setExporting] = useState(false);

  const session = useMemo(
    () => [...sessions.upcoming, ...sessions.past, ...sessions.cancelled].find((candidate) => candidate.id === id),
    [sessions.upcoming, sessions.past, sessions.cancelled, id],
  );
  const canResend = useMemo(() => sessions.upcoming.some((candidate) => candidate.id === id), [sessions.upcoming, id]);
  const canRecordAttendance = hasStarted(session);
  const programName = programs?.find((program) => program.id === session?.relatedProgramId)?.name;
  const list = useMemo(() => registrants.data ?? [], [registrants.data]);
  const searchTerm = search.trim();
  const visible = useMemo(() => {
    if (!searchTerm) return list;
    const needle = normalizeText(searchTerm);
    return list.filter((registrant) => normalizeText(`${registrant.displayName} ${registrant.email}`).includes(needle));
  }, [list, searchTerm]);

  const failure = sessions.isError ? sessions : registrants.isError ? registrants : null;
  const forbidden = failure?.error?.status === 403;
  const loading = sessions.isLoading || registrants.isLoading;
  const missing = !loading && !failure && !session;

  async function exportCsv() {
    setExporting(true);
    try {
      const filename = await downloadSessionRegistrantsCsv(id);
      toast.success(`Se descargó ${filename}`);
    } catch {
      toast.error(EXPORT_FAILED_MESSAGE);
    } finally {
      setExporting(false);
    }
  }

  const emptyState = searchTerm ? (
    <EmptyState
      variant="filtered"
      title="Nadie coincide con la búsqueda"
      description="Probá con otro nombre o correo."
      action={<Button type="button" variant="outline" className="max-md:h-11" onClick={() => setSearch('')}>Limpiar búsqueda</Button>}
    />
  ) : (
    <EmptyState icon={Users} title="Nadie reservó lugar todavía" description="Cuando alguien se inscriba, lo ves acá." />
  );

  function renderBody() {
    if (loading) return <LoadingState />;
    if (failure) return <LoadErrorState error={failure.error} onRetry={failure.refetch} resource="los inscriptos" distinguishForbidden />;
    if (missing) return <EmptyState icon={Users} title="No encontramos esa reunión" description="Pudo haberse eliminado o el enlace es incorrecto." />;
    return (
      <>
        {session.status === 'CANCELLED' && <CancelledNotice session={session} />}
        <SessionSummary session={session} programName={programName} />
        <EmailNotice session={session} canResend={canResend} list={list} />
        {session.status === 'SCHEDULED' && !canRecordAttendance && (
          <p className="text-size-12 text-ink-soft">La asistencia se puede marcar desde que empieza la reunión.</p>
        )}
        {list.length > 0 && (
          <TableToolbar search={search} onSearchChange={setSearch} searchLabel="Buscar inscriptos" searchPlaceholder="Buscar por nombre o correo" />
        )}
        <RegistrantsList key={searchTerm} sessionId={id} registrants={visible} canResend={canResend} canRecordAttendance={canRecordAttendance} emptyState={emptyState} />
      </>
    );
  }

  const canExport = !loading && !failure && !missing && list.length > 0;

  return (
    <PageContainer
      title={session ? session.title : 'Inscriptos'}
      description={session ? `${describeSchedule(session).weekdayLabel} · Quiénes reservaron lugar en esta reunión.` : 'Quiénes reservaron lugar en esta reunión.'}
      action={
        forbidden || missing ? null : (
          <div className="flex items-center gap-1 max-md:w-full">
            <Button type="button" variant="outline" className="max-md:h-11 max-md:flex-1" disabled={!canExport} loading={exporting} onClick={exportCsv}>
              <Download aria-hidden="true" />
              Exportar CSV
            </Button>
            <InfoTip label="Qué incluye la exportación">Descarga nombre, correo y fecha de inscripción de todas las personas inscriptas.</InfoTip>
          </div>
        )
      }
    >
      <div className="flex flex-col gap-4" aria-live="polite">
        {renderBody()}
      </div>
    </PageContainer>
  );
}
