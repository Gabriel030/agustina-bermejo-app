import { useMemo, useState } from 'react';
import { useLocation, useParams, useSearchParams } from 'react-router-dom';
import { BookOpen, Download } from 'lucide-react';
import { ChoiceChip } from '@/components/ChoiceChip';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Stagger } from '@/components/Stagger';
import { StatCard } from '@/components/StatCard';
import { Button } from '@/components/ui/button';
import { DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuTrigger } from '@/components/ui/dropdown-menu';
import { toast } from '@/components/ui/toast-store';
import { DataTable } from '@/components/table/DataTable';
import { buildClassBookColumns } from '@/features/attendance/components/classBookColumns';
import { ClassSessionSheet } from '@/features/attendance/components/ClassSessionSheet';
import { downloadClassBook, useClassBook } from '@/features/attendance/hooks/useClassBook';
import { countByView, filterByView } from '@/features/attendance/lib/classBook';

const VIEWS = [
  ['all', 'Todas'],
  ['withoutTopic', 'Sin tema'],
  ['canceled', 'Canceladas'],
];

const SUMMARY = [
  ['taught', 'Clases dictadas'],
  ['withoutTopic', 'Sin tema'],
  ['canceled', 'Canceladas'],
];

function ClassBookSummary({ counts }) {
  return (
    <div className="grid grid-cols-3 gap-3" role="group" aria-label="Resumen de la comisión">
      <Stagger>
        {SUMMARY.map(([key, label]) => (
          <StatCard key={key} label={label} className="p-3 md:p-5">
            <span className="font-heading text-size-22 font-bold text-ink md:text-size-26">{counts[key]}</span>
          </StatCard>
        ))}
      </Stagger>
    </div>
  );
}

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
  const { pathname } = useLocation();
  const type = searchParams.get('type') === 'COURSE' ? 'COURSE' : 'PROGRAM';
  const isTeacher = pathname.split('/')[1] === 'docente';
  const classBook = useClassBook(type, sectionId);
  const [view, setView] = useState('all');
  const [selectedId, setSelectedId] = useState(null);
  const [exporting, setExporting] = useState(false);

  const entries = useMemo(() => classBook.data?.items ?? [], [classBook.data]);
  const counts = useMemo(() => countByView(entries), [entries]);
  const visible = useMemo(() => filterByView(entries, view), [entries, view]);
  const columns = useMemo(() => buildClassBookColumns((entry) => setSelectedId(entry.classSessionId)), []);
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

  const emptyState = view === 'all'
    ? <EmptyState icon={BookOpen} title="Todavía no hay clases registradas en esta comisión" description="Las clases aparecen acá cuando se toma la asistencia." />
    : <EmptyState variant="filtered" title="Nada para mostrar con ese filtro" onClearFilters={() => setView('all')} />;

  function renderBody() {
    if (classBook.isLoading) return <LoadingState />;
    if (classBook.isError) return <LoadErrorState error={classBook.error} onRetry={classBook.refetch} resource="el libro de temas" distinguishForbidden />;
    return (
      <>
        {entries.length > 0 && <ClassBookSummary counts={counts} />}
        {entries.length > 0 && (
          <div className="flex flex-wrap gap-2" role="group" aria-label="Ver clases">
            {VIEWS.map(([value, label]) => (
              <ChoiceChip key={value} selected={view === value} onClick={() => setView(value)}>
                {label} ({counts[value]})
              </ChoiceChip>
            ))}
          </div>
        )}
        <DataTable
          columns={columns}
          data={visible}
          getRowId={(entry) => String(entry.classSessionId)}
          initialSorting={[{ id: 'classDate', desc: false }]}
          minWidth={720}
          caption="Clases de la comisión"
          emptyState={emptyState}
          filteredEmptyState={emptyState}
        />
      </>
    );
  }

  return (
    <PageContainer title="Libro de temas" description="El tema dictado en cada clase de la comisión." action={exportMenu}>
      {renderBody()}
      <ClassSessionSheet entry={selected} type={type} sectionId={sectionId} isTeacher={isTeacher} onClose={() => setSelectedId(null)} />
    </PageContainer>
  );
}
