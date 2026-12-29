import { SearchX, CircleCheck, Hourglass, Clock, Users } from 'lucide-react';
import { useMemo, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { PageContainer } from '@/components/PageContainer';
import { PageTitle } from '@/components/PageTitle';
import { Card } from '@/components/Card';
import { Skeleton } from '@/components/Skeleton';
import { EmptyState } from '@/components/EmptyState';
import { Breadcrumb } from '@/components/Breadcrumb';
import { Buscador } from '@/components/Buscador';
import { LoadErrorState } from '@/components/LoadErrorState';
import { TabCount } from '@/components/TabCount';
import { Tabs, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { DataTable } from '@/components/table/DataTable';
import { formatearFechaHora } from '@/lib/avisos';
import { useTodosLosDestinatariosDeAviso, useReadReceiptsDeSeccion } from '../hooks/useAvisos';
import { useStaffSectionContext } from '../hooks/useStaffSectionContext';
import { canInspectReaders, dispatchDate, matchesRecipient, splitRecipients } from '../lib/readReceipts';

const PAGE_SIZE = 10;

function buildColumns(basePath, showReadAt) {
  const columns = [
    {
      id: 'name',
      header: 'Alumno',
      accessorKey: 'name',
      meta: { cardTitle: true },
      sortingFn: (a, b) => a.original.name.localeCompare(b.original.name, 'es'),
      cell: ({ row }) => (
        <Link to={`${basePath}/alumnos/${row.original.studentId}`} className="text-size-13 font-semibold text-primary hover:underline">
          {row.original.name}
        </Link>
      ),
    },
    {
      id: 'file',
      header: 'Legajo',
      accessorKey: 'file',
      enableSorting: false,
      cell: ({ row }) => <span className="tabular-nums text-ink-faint">{row.original.file}</span>,
    },
  ];
  if (showReadAt) {
    columns.push({
      id: 'readAt',
      header: 'Lo abrió',
      accessorKey: 'readAt',
      enableSorting: false,
      cell: ({ row }) => <span className="tabular-nums text-ink-faint">{formatearFechaHora(row.original.readAt)}</span>,
    });
  }
  return columns;
}

function emptyStateFor(tab, search) {
  if (search.trim()) return <EmptyState icon={SearchX} title="Sin resultados" description="Probá con otra búsqueda." />;
  if (tab === 'unread') return <EmptyState icon={CircleCheck} title="Lo abrieron todos" description="Ya no queda nadie sin abrirlo." />;
  return <EmptyState icon={Hourglass} title="Todavía nadie lo abrió" description="Puede tardar un rato en registrarse." />;
}

export function StaffAnnouncementReaders() {
  const { cycleId, sectionId, announcementId } = useParams();
  const navigate = useNavigate();
  const [search, setSearch] = useState('');
  const [chosenTab, setChosenTab] = useState(null);
  const { basePath, sectionType, sectionLabel, announcementsPath, breadcrumb } = useStaffSectionContext(cycleId, sectionId);
  const announcementsQuery = useReadReceiptsDeSeccion(sectionId, sectionType);
  const announcement = announcementsQuery.data?.find((candidate) => String(candidate.id) === String(announcementId));
  const recipientsQuery = useTodosLosDestinatariosDeAviso(announcement && canInspectReaders(announcement) ? announcementId : undefined);
  const { unread, read } = useMemo(() => splitRecipients(recipientsQuery.data ?? []), [recipientsQuery.data]);
  const tab = chosenTab ?? (unread.length ? 'unread' : 'read');
  const visible = (tab === 'unread' ? unread : read).filter((recipient) => matchesRecipient(recipient, search));
  const columns = useMemo(() => buildColumns(basePath, tab === 'read'), [basePath, tab]);

  const header = (
    <div className="flex flex-col gap-1.5">
      <Breadcrumb items={[...breadcrumb, { label: 'Avisos', to: announcementsPath }, { label: 'Quién lo abrió' }]} />
      <PageTitle>{announcement?.title ?? 'Quién lo abrió'}</PageTitle>
      {sectionLabel && <p className="text-size-12-5 text-ink-faint">{sectionLabel}</p>}
      {announcement && recipientsQuery.data && (
        <p className="text-size-12-5 text-ink-faint">
          Enviado {dispatchDate(announcement)} · {read.length} de {recipientsQuery.data.length} lo abrieron
        </p>
      )}
    </div>
  );

  function changeTab(next) {
    setChosenTab(next);
    setSearch('');
  }

  let body;
  if (announcementsQuery.isError) {
    body = <LoadErrorState error={announcementsQuery.error} onRetry={() => announcementsQuery.refetch()} resource="el aviso" backTo={announcementsPath} backLabel="los avisos" />;
  } else if (recipientsQuery.isError) {
    body = <LoadErrorState error={recipientsQuery.error} onRetry={() => recipientsQuery.refetch()} resource="quién lo abrió" />;
  } else if (announcementsQuery.isLoading || !sectionType || (announcement && recipientsQuery.isLoading)) {
    body = (
      <Card className="flex flex-col gap-2 p-3" aria-busy="true" aria-label="Cargando">
        {Array.from({ length: 7 }, (_, index) => <Skeleton key={index} className="h-11 w-full rounded-card" />)}
      </Card>
    );
  } else if (!announcement) {
    body = <LoadErrorState error={{ status: 404 }} backTo={announcementsPath} backLabel="los avisos" />;
  } else if (!canInspectReaders(announcement)) {
    body = (
      <Card className="p-6">
        <EmptyState icon={Clock} title="Este aviso no tiene registro de aperturas" description="Se envió antes de que existiera el acuse de lectura o todavía no se envió." />
      </Card>
    );
  } else if (!recipientsQuery.data?.length) {
    body = (
      <Card className="p-6">
        <EmptyState icon={Users} title="Este aviso no tuvo destinatarios" description="No había alumnos inscriptos cuando se envió." />
      </Card>
    );
  } else {
    body = (
      <Card className="flex flex-col gap-3 p-3 md:p-5">
        <Tabs value={tab} onValueChange={changeTab}>
          <TabsList variant="line">
            <TabsTrigger value="unread">
              Sin abrir
              <TabCount count={unread.length} />
            </TabsTrigger>
            <TabsTrigger value="read">
              Lo abrieron
              <TabCount count={read.length} />
            </TabsTrigger>
          </TabsList>
        </Tabs>
        <Buscador value={search} onChange={setSearch} placeholder="Buscar por nombre o legajo" />
        <DataTable
          compact
          columns={columns}
          data={visible}
          getRowId={(recipient) => String(recipient.studentId)}
          onRowClick={(recipient) => navigate(`${basePath}/alumnos/${recipient.studentId}`)}
          initialSorting={[{ id: 'name', desc: false }]}
          minWidth={480}
          pageSize={PAGE_SIZE}
          emptyState={emptyStateFor(tab, search)}
        />
      </Card>
    );
  }

  return (
    <PageContainer className="gap-3 md:gap-6">
      {header}
      {body}
    </PageContainer>
  );
}
