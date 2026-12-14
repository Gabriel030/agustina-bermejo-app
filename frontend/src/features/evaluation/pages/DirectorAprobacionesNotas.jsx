import { useMemo, useState } from 'react';
import { Card } from '@/components/Card';
import { PageContainer } from '@/components/PageContainer';
import { EmptyState } from '@/components/EmptyState';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { Buscador } from '@/components/Buscador';
import { ModalMotivo } from '@/components/ModalMotivo';
import { StickyActionBar } from '@/components/StickyActionBar';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { NativeSelect } from '@/components/ui/native-select';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { toast } from '@/components/ui/toast-store';
import { describeError } from '@/api/describeError';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { formatearFecha } from '@/lib/comisiones';
import { GradePublicationDetailSheet } from '../components/GradePublicationDetailSheet';
import {
  useAuthorizeGradeItems,
  useGradePublicationInbox,
  useReturnGradeItem,
} from '../hooks/useGradePublicationInbox';
import { evaluationLabel, sectionKindFilterLabel, slotId, summarizeAuthorization, uniqueOptions } from '../lib/gradePublicationInbox';

const NO_FILTERS = {};
const NO_ROWS = [];
const COMPACT_QUERY = '(width < 48rem)';

function Filters({ filters, onChange, terms, submitters }) {
  return (
    <div className="flex flex-wrap items-center gap-2">
      <Buscador value={filters.query ?? ''} onChange={(query) => onChange({ ...filters, query })} placeholder="Buscar por materia o comisión" ariaLabel="Buscar por materia o comisión" className="w-full md:w-64" />
      <NativeSelect aria-label="Período" value={filters.termId ?? ''} onChange={(event) => onChange({ ...filters, termId: event.target.value })} className="w-full md:w-44">
        <option value="">Todos los períodos</option>
        {terms.map((term) => (
          <option key={term.id} value={term.id}>
            {term.label}
          </option>
        ))}
      </NativeSelect>
      <NativeSelect aria-label="Enviada por" value={filters.submittedById ?? ''} onChange={(event) => onChange({ ...filters, submittedById: event.target.value })} className="w-full md:w-48">
        <option value="">Enviada por: todos</option>
        {submitters.map((person) => (
          <option key={person.id} value={person.id}>
            {person.label}
          </option>
        ))}
      </NativeSelect>
      <NativeSelect aria-label="Tipo de comisión" value={filters.sectionKind ?? ''} onChange={(event) => onChange({ ...filters, sectionKind: event.target.value })} className="w-full md:w-44">
        {['', 'PROGRAM', 'COURSE'].map((value) => (
          <option key={value} value={value}>
            {sectionKindFilterLabel(value)}
          </option>
        ))}
      </NativeSelect>
    </div>
  );
}

function RowsTable({ rows, selected, allSelected, someSelected, onToggle, onToggleAll, onOpen }) {
  return (
    <div className="overflow-x-auto">
      <Table>
        <caption className="sr-only">Evaluaciones pendientes de publicar</caption>
        <TableHeader>
          <TableRow>
            <TableHead scope="col" className="w-14">
              <Checkbox checked={allSelected ? true : someSelected ? 'indeterminate' : false} onCheckedChange={onToggleAll} aria-label="Elegir todas" className="size-6" />
            </TableHead>
            <TableHead scope="col">Materia · comisión</TableHead>
            <TableHead scope="col">Evaluación</TableHead>
            <TableHead scope="col">Notas</TableHead>
            <TableHead scope="col">Enviada por</TableHead>
            <TableHead scope="col">Enviada</TableHead>
            <TableHead scope="col">
              <span className="sr-only">Acciones</span>
            </TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          {rows.map((row) => (
            <TableRow key={slotId(row)} data-state={selected.has(slotId(row)) ? 'selected' : undefined}>
              <TableCell>
                <Checkbox checked={selected.has(slotId(row))} onCheckedChange={() => onToggle(row)} aria-label={`Elegir ${evaluationLabel(row)} de ${row.subjectName}`} className="size-6" />
              </TableCell>
              <TableCell>
                <div className="font-semibold text-ink">{row.subjectName}</div>
                <div className="text-size-12 text-ink-faint">{row.sectionName}</div>
              </TableCell>
              <TableCell>{evaluationLabel(row)}</TableCell>
              <TableCell className="tabular-nums">{row.gradeCount === 1 ? '1 nota' : `${row.gradeCount} notas`}</TableCell>
              <TableCell>{row.submittedByName}</TableCell>
              <TableCell className="text-ink-faint">{formatearFecha(row.submittedAt) ?? '—'}</TableCell>
              <TableCell>
                <Button type="button" variant="outline" onClick={() => onOpen(row)} className="min-h-11 md:min-h-8">
                  Revisar
                </Button>
              </TableCell>
            </TableRow>
          ))}
        </TableBody>
      </Table>
    </div>
  );
}

function RowsCards({ rows, selected, allSelected, someSelected, onToggle, onToggleAll, onOpen }) {
  return (
    <div className="flex flex-col gap-2 p-3">
      <label className="flex min-h-11 items-center gap-3 text-size-13 text-ink-soft">
        <Checkbox checked={allSelected ? true : someSelected ? 'indeterminate' : false} onCheckedChange={onToggleAll} className="size-6" />
        Elegir todas
      </label>
      {rows.map((row) => (
        <div key={slotId(row)} className="flex items-start gap-2 rounded-card border border-border p-3 data-[selected=true]:border-primary data-[selected=true]:bg-accent-soft" data-selected={selected.has(slotId(row))}>
          <Checkbox checked={selected.has(slotId(row))} onCheckedChange={() => onToggle(row)} aria-label={`Elegir ${evaluationLabel(row)} de ${row.subjectName}`} className="mt-1 size-6" />
          <div className="flex min-w-0 flex-1 flex-col gap-1">
            <b className="text-ink">{row.subjectName}</b>
            <span className="text-size-12 text-ink-faint">{row.sectionName}</span>
            <span className="text-size-13">
              {evaluationLabel(row)} · {row.gradeCount === 1 ? '1 nota' : `${row.gradeCount} notas`}
            </span>
            <span className="text-size-12 text-ink-faint">
              {row.submittedByName} · {formatearFecha(row.submittedAt) ?? '—'}
            </span>
            <Button type="button" variant="outline" onClick={() => onOpen(row)} className="mt-1 min-h-11 self-start">
              Revisar
            </Button>
          </div>
        </div>
      ))}
    </div>
  );
}

export function DirectorAprobacionesNotas() {
  const compact = useMediaQuery(COMPACT_QUERY);
  const [filters, setFilters] = useState(NO_FILTERS);
  const all = useGradePublicationInbox(NO_FILTERS);
  const list = useGradePublicationInbox(filters);
  const authorize = useAuthorizeGradeItems();
  const returnItem = useReturnGradeItem();
  const [selectedIds, setSelectedIds] = useState(() => new Set());
  const [opened, setOpened] = useState(null);
  const [publishing, setPublishing] = useState(null);
  const [publishError, setPublishError] = useState(null);
  const [returning, setReturning] = useState(null);

  const rows = list.data ?? NO_ROWS;
  const terms = useMemo(() => uniqueOptions(all.data ?? NO_ROWS, 'termId', 'termLabel'), [all.data]);
  const submitters = useMemo(() => uniqueOptions(all.data ?? NO_ROWS, 'submittedById', 'submittedByName'), [all.data]);
  const selected = useMemo(() => new Set(rows.map(slotId).filter((id) => selectedIds.has(id))), [rows, selectedIds]);
  const selectedRows = rows.filter((row) => selected.has(slotId(row)));
  const selectedGrades = selectedRows.reduce((sum, row) => sum + row.gradeCount, 0);
  const allSelected = rows.length > 0 && selected.size === rows.length;
  const someSelected = selected.size > 0 && !allSelected;

  function toggle(row) {
    setSelectedIds((current) => {
      const next = new Set(current);
      if (next.has(slotId(row))) next.delete(slotId(row));
      else next.add(slotId(row));
      return next;
    });
  }

  function toggleAll() {
    setSelectedIds(allSelected ? new Set() : new Set(rows.map(slotId)));
  }

  function openPublish(targets) {
    setPublishError(null);
    setPublishing(targets);
  }

  function confirmPublish() {
    const targets = publishing;
    authorize.mutate(targets, {
      onSuccess: (result) => {
        toast.success(summarizeAuthorization(result));
        setPublishing(null);
        setOpened(null);
        setSelectedIds(new Set());
      },
      onError: (error) => setPublishError(describeError(error).message),
    });
  }

  async function confirmReturn(reason) {
    try {
      await returnItem.mutateAsync({ slot: returning, reason });
      toast.success('Devuelta al docente');
      setReturning(null);
      setOpened(null);
      return true;
    } catch (error) {
      toast.error(describeError(error).message);
      return false;
    }
  }

  const filtered = Object.values(filters).some(Boolean);

  return (
    <PageContainer title="Notas por publicar" description="Evaluaciones que los docentes enviaron a autorización" back={{ to: '/director/aprobaciones', label: 'Aprobaciones' }}>
      {list.isLoading ? (
        <Card className="flex flex-col gap-3 p-4" aria-busy="true" aria-label="Cargando la bandeja">
          <Skeleton className="h-10 w-full" />
          <Skeleton className="h-10 w-full" />
          <Skeleton className="h-10 w-full" />
        </Card>
      ) : list.isError ? (
        <LoadErrorState error={list.error} onRetry={() => list.refetch()} resource="la bandeja" distinguishForbidden />
      ) : (
        <>
          <Card className="flex flex-col gap-0 p-0">
            <div className="border-b border-border p-3">
              <Filters filters={filters} onChange={setFilters} terms={terms} submitters={submitters} />
            </div>
            {rows.length === 0 ? (
              <EmptyState
                title={filtered ? 'Ninguna evaluación coincide' : 'Nada para publicar'}
                description={filtered ? 'Probá con otros filtros.' : 'Cuando un docente envíe notas a autorización, van a aparecer acá.'}
              />
            ) : compact ? (
              <RowsCards rows={rows} selected={selected} allSelected={allSelected} someSelected={someSelected} onToggle={toggle} onToggleAll={toggleAll} onOpen={setOpened} />
            ) : (
              <RowsTable rows={rows} selected={selected} allSelected={allSelected} someSelected={someSelected} onToggle={toggle} onToggleAll={toggleAll} onOpen={setOpened} />
            )}
            <div className="border-t border-border px-4 py-2.5 text-size-12 text-ink-faint">
              {rows.length === 1 ? '1 evaluación pendiente' : `${rows.length} evaluaciones pendientes`}
            </div>
          </Card>
          {selected.size > 0 && (
            <StickyActionBar
              summary={selected.size === 1 ? '1 seleccionada' : `${selected.size} seleccionadas`}
              hint={selectedGrades === 1 ? '1 nota' : `${selectedGrades} notas`}
              aria-label="Publicar evaluaciones seleccionadas"
            >
              <Button type="button" variant="primary" onClick={() => openPublish(selectedRows)} className="min-h-11">
                Publicar {selected.size}
              </Button>
            </StickyActionBar>
          )}
        </>
      )}
      <GradePublicationDetailSheet row={opened} onClose={() => setOpened(null)} onPublish={(row) => openPublish([row])} onReturn={setReturning} />
      <ConfirmActionDialog
        open={Boolean(publishing)}
        onOpenChange={(open) => !open && setPublishing(null)}
        title={`Publicar ${publishing?.length === 1 ? '1 evaluación' : `${publishing?.length ?? 0} evaluaciones`}`}
        description="Los alumnos las ven y reciben un aviso. Si alguna falla, no se publica ninguna."
        confirmLabel={publishError ? 'Reintentar' : 'Publicar'}
        confirmVariant="primary"
        pending={authorize.isPending}
        onConfirm={confirmPublish}
      >
        {publishError && (
          <p role="alert" className="rounded-card bg-danger-bg px-3 py-2.5 text-size-12-5 text-ink">
            <b>No se publicó ninguna.</b> {publishError} Actualizamos la lista; tu selección sigue.
          </p>
        )}
      </ConfirmActionDialog>
      <ModalMotivo
        open={Boolean(returning)}
        onClose={() => setReturning(null)}
        onConfirmar={confirmReturn}
        confirmando={returnItem.isPending}
        requerido
        titulo="Devolver al docente"
        descripcion="Vuelve a borrador y el docente recibe tu motivo."
        placeholder="¿Qué tiene que corregir?"
        confirmarLabel="Devolver"
        mensajeRequerido="El motivo es obligatorio."
        maxLength={500}
        showCounter
      />
    </PageContainer>
  );
}
