import { DataTable } from '@/components/table/DataTable';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { TabCount } from '@/components/TabCount';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs';
import { useStaffSections } from '@/features/identity/hooks/useStaffSections';

const ROLE_LABEL = { TEACHER: 'Docente', PRECEPTOR: 'Preceptor' };

const KIND_LABEL = {
  SUBJECT_SECTION: 'Comisión',
  COURSE_SECTION: 'Comisión de curso',
  PROGRAM_COHORT: 'Cohorte',
  COURSE: 'Curso',
};

const SECTION_KINDS = ['SUBJECT_SECTION', 'COURSE_SECTION'];

function sectionTitle({ kind, name, context }) {
  const parts = SECTION_KINDS.includes(kind) ? [context, name] : [name, context];
  return parts.filter(Boolean).join(' · ');
}

const COLUMNS = [
  {
    id: 'section',
    header: 'Comisión',
    accessorFn: sectionTitle,
    meta: { cardTitle: true, rowHeader: true },
    cell: ({ row }) => (
      <div className="min-w-0">
        <span className="font-semibold text-ink">{sectionTitle(row.original)}</span>
        <div className="text-size-12 font-normal text-ink-faint">
          {[row.original.code, ROLE_LABEL[row.original.role]].filter(Boolean).join(' · ')}
        </div>
      </div>
    ),
  },
  {
    id: 'kind',
    header: 'Tipo',
    accessorFn: (row) => KIND_LABEL[row.kind],
  },
];

function SectionTable({ sections, isLoading, caption, emptyTitle }) {
  return (
    <DataTable
      columns={COLUMNS}
      data={sections}
      isLoading={isLoading}
      getRowId={(row) => `${row.role}-${row.kind}-${row.targetId}`}
      minWidth={480}
      caption={caption}
      emptyState={<EmptyState title={emptyTitle} className="py-8" />}
    />
  );
}

function SectionsContent({ personId }) {
  const { data, isLoading, isError, error, refetch } = useStaffSections(personId);

  if (isError) return <LoadErrorState error={error} onRetry={refetch} resource="las comisiones" bare />;

  const current = data?.current ?? [];
  const past = data?.past ?? [];
  return (
    <Tabs defaultValue="current" className="flex flex-col gap-4">
      <TabsList variant="line">
        <TabsTrigger value="current">
          En curso <TabCount count={current.length} />
        </TabsTrigger>
        <TabsTrigger value="history">
          Historial <TabCount count={past.length} />
        </TabsTrigger>
      </TabsList>
      <TabsContent value="current">
        <SectionTable sections={current} isLoading={isLoading} caption="Comisiones en curso" emptyTitle="No tiene comisiones en curso" />
      </TabsContent>
      <TabsContent value="history">
        <SectionTable sections={past} isLoading={isLoading} caption="Historial de comisiones" emptyTitle="Todavía no hay comisiones en el historial" />
      </TabsContent>
    </Tabs>
  );
}

export function StaffSections({ personId }) {
  return (
    <div>
      <h3 className="mb-2 text-size-12 font-semibold uppercase tracking-wider text-ink-faint">Comisiones</h3>
      <SectionsContent personId={personId} />
    </div>
  );
}
