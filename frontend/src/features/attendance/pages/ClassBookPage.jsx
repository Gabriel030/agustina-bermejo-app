import { useMemo, useState } from 'react';
import { useParams, useSearchParams } from 'react-router-dom';
import { BookOpen, Download } from 'lucide-react';
import { EmptyState } from '@/components/EmptyState';
import { KpiFilterChip } from '@/components/KpiFilterChip';
import { KpiSegmentedGroup } from '@/components/KpiSegmentedGroup';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';
import { toast } from '@/components/ui/toast-store';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { buildClassBookColumns } from '@/features/attendance/components/classBookColumns';
import { ClassSessionSheet } from '@/features/attendance/components/ClassSessionSheet';
import { downloadClassBook, useClassBook } from '@/features/attendance/hooks/useClassBook';
import { countByView, filterByTopic, filterByView } from '@/features/attendance/lib/classBook';
import { canReadTeacherAttendance, canRecordTeacherAttendance } from '@/features/attendance/lib/teacherAttendance';
import { useMyPermissions } from '@/hooks/useMyPermissions';
import { useActiveRole } from '@/hooks/useActiveRole';

const VIEWS = [
  ['all', 'Todas'],
  ['withoutTopic', 'Sin tema'],
  ['canceled', 'Canceladas'],
];

function LoadingState() {
  return (
    <div className="flex flex-col gap-3" aria-busy="true">
      <span className="sr-only">Cargando el libro de temas</span>
      {[0, 1, 2, 3, 4].map((row) => (
        <Skeleton key={row} className="h-12" />
      ))}
    </div>
  );
}

export function ClassBookPage() {
  const { sectionId } = useParams();
  const [searchParams] = useSearchParams();
    const type = searchParams.get('type') === 'COURSE' ? 'COURSE' : 'PROGRAM';
  const { roleBase } = useActiveRole();
  const isTeacher = roleBase === 'docente';
  const { permissionCodes } = useMyPermissions();
  const showTeacherAttendance = canReadTeacherAttendance(permissionCodes);
  const canRecordTeacher = canRecordTeacherAttendance(permissionCodes, roleBase);
  const classBook = useClassBook(type, sectionId);
  const [view, setView] = useState('all');
  const [query, setQuery] = useState('');
  const [selectedId, setSelectedId] = useState(null);
  const [exporting, setExporting] = useState(false);

  const entries = useMemo(() => classBook.data?.items ?? [], [classBook.data]);
  const searched = useMemo(() => filterByTopic(entries, query), [entries, query]);
  const counts = useMemo(() => countByView(searched), [searched]);
  const visible = useMemo(() => filterByView(searched, view), [searched, view]);
  const columns = useMemo(
    () => buildClassBookColumns((entry) => setSelectedId(entry.classSessionId), { showTeacherAttendance }),
    [showTeacherAttendance],
  );
  const selected = entries.find((entry) => entry.classSessionId === selectedId) ?? null;

  async function exportBook(format) {
    setExporting(true);
    try {
      const filename = await downloadClassBook(type, sectionId, format);
      toast.success(`Se descargó ${filename}`);
    } catch {
      toast.error('No pudimos descargar el libro de temas. Probá de nuevo.');
    } finally {
      setExporting(false);
    }
  }

  const exportMenu = isTeacher ? null : (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button type="button" variant="outline" className="max-md:h-11" disabled={classBook.isLoading || classBook.isError || entries.length === 0 || exporting}>
          <Download aria-hidden="true" />
          Descargar
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        <DropdownMenuItem onSelect={() => exportBook('xlsx')}>Excel</DropdownMenuItem>
        <DropdownMenuItem onSelect={() => exportBook('pdf')}>PDF</DropdownMenuItem>
      </DropdownMenuContent>
    </DropdownMenu>
  );

  function clearFilters() {
    setView('all');
    setQuery('');
  }

  const emptyState = view === 'all' && !query.trim()
    ? <EmptyState icon={BookOpen} title="Todavía no hay clases registradas en esta comisión" description="Las clases aparecen acá cuando se toma la asistencia." />
    : <EmptyState variant="filtered" title="Nada para mostrar con ese filtro" onClearFilters={clearFilters} />;

  function renderBody() {
    if (classBook.isLoading) return <LoadingState />;
    if (classBook.isError) return <LoadErrorState error={classBook.error} onRetry={classBook.refetch} resource="el libro de temas" distinguishForbidden />;
    return (
      <>
        {entries.length > 0 && (
          <KpiSegmentedGroup label="Ver clases">
            {VIEWS.map(([value, label]) => (
              <KpiFilterChip key={value} variant="segmented" label={label} count={counts[value]} pressed={view === value} onClick={() => setView(value)} />
            ))}
          </KpiSegmentedGroup>
        )}
        <div className="flex flex-col gap-3">
          {entries.length > 0 && (
            <TableToolbar
              search={query}
              onSearchChange={(text) => setQuery(text)}
              searchLabel="Buscar por tema"
              searchPlaceholder="Buscar por tema"
              activeFilters={query ? 1 : 0}
              onClearFilters={() => setQuery('')}
            />
          )}
          <DataTable
            columns={columns}
            data={visible}
            getRowId={(entry) => String(entry.classSessionId)}
            initialSorting={[{ id: 'classDate', desc: false }]}
            minWidth={showTeacherAttendance ? 860 : 720}
            caption="Clases de la comisión"
            emptyState={emptyState}
            filteredEmptyState={emptyState}
          />
        </div>
      </>
    );
  }

  return (
    <PageContainer title="Libro de temas" description="El tema dictado en cada clase de la comisión." action={exportMenu}>
      {renderBody()}
      <ClassSessionSheet
        entry={selected}
        type={type}
        sectionId={sectionId}
        isTeacher={isTeacher}
        teacherAttendance={{ visible: showTeacherAttendance, canRecord: canRecordTeacher }}
        onClose={() => setSelectedId(null)}
      />
    </PageContainer>
  );
}
