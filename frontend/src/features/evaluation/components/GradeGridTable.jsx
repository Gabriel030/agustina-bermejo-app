import { RepeaterMark } from '@/components/RepeaterMark';
import { OtherCohortMark } from '@/components/OtherCohortMark';
import { otherCohortCode, referenceCohort } from '@/lib/cohortReference';
import { useEffect, useMemo, useRef, useState } from 'react';
import { flexRender, getCoreRowModel, getFacetedRowModel, getFacetedUniqueValues, getFilteredRowModel, getSortedRowModel, useReactTable } from '@tanstack/react-table';
import { ChevronDown, ChevronRight, ChevronUp, ChevronsUpDown, Lock } from 'lucide-react';
import { Link } from 'react-router-dom';
import { StatusPill } from '@/components/StatusPill';
import { ColumnFilter } from '@/components/table/ColumnFilter';
import { multiSelectFilter } from '@/components/table/multiSelectFilter';
import { Button } from '@/components/ui/button';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/components/ui/table';
import { cn } from '@/lib/utils';
import {
  GRID_CONDITION,
  draftKey,
  findSavedCell,
  formatScore,
  gradeColumnKey,
  gradeColumnLabel,
  columnLoadSummary,
  hasColumnDrafts,
  isColumnLocked,
  isColumnPending,
  isColumnPublishable,
  isColumnReturned,
  SECRETARIAT_AUTHORIZATION,
  pendingRequirementsText,
} from '../lib/gradeGrid';
import { GradeEntryCell } from './GradeEntryCell';
import { GradeReadCell } from './GradeReadCell';
import { BOARD_RESULT } from '../lib/examBoardGrades';
import { buildBoardColumns } from './examBoardColumns';

const STICKY_LEFT = 'sticky left-0 z-20 w-[112px] min-w-[112px] max-w-[112px] bg-dialog-bg whitespace-normal shadow-(--sh-sticky-left) md:w-[170px] md:min-w-[170px] md:max-w-[170px]';
const STICKY_RIGHT = 'sticky right-0 z-20 min-w-[56px] bg-dialog-bg text-right shadow-(--sh-sticky-right) md:min-w-[72px]';
const NO_COLUMNS = [];
const FINAL_DISABLED_REASON = 'Se carga desde la mesa de examen';

function PublishHeader({ column, students, hasDrafts, boardHref, circuit, onPublish }) {
  if (column.type === 'FINAL') {
    return boardHref ? (
      <Link to={boardHref} className="text-size-12 font-semibold text-primary underline-offset-2 hover:underline">
        Ver mesa
      </Link>
    ) : null;
  }
  const label = gradeColumnLabel(column);
  if (column.published === true) {
    return (
      <StatusPill tone="success" className="px-2 py-0.5 normal-case tracking-normal" icon={Lock}>
        Publicada
      </StatusPill>
    );
  }
  if (isColumnPending(column)) {
    return (
      <span className="flex flex-col items-end gap-0.5" title="Dirección la está revisando. No se puede editar hasta que la publique o la devuelva.">
        <StatusPill tone="warning" className="px-2 py-0.5 normal-case tracking-normal" icon={Lock}>
          Pendiente de autorización
        </StatusPill>
        <span className="text-size-11 text-ink-faint">Bloqueada · en revisión</span>
      </span>
    );
  }
  const needsAuthorization = circuit === SECRETARIAT_AUTHORIZATION;
  const returned = isColumnReturned(column);
  const { loaded, total } = columnLoadSummary(students, column);
  const reason = hasDrafts ? (needsAuthorization ? 'Guardá las notas antes de enviar' : 'Guardá las notas antes de publicar') : loaded === 0 ? (needsAuthorization ? 'Cargá al menos una nota para enviar' : 'Cargá al menos una nota para publicar') : undefined;
  return (
    <div className="flex flex-col items-end gap-1">
      <StatusPill tone={returned ? 'danger' : loaded ? 'warning' : 'neutral'} className="px-2 py-0.5 normal-case tracking-normal">
        {returned ? 'Devuelta' : loaded ? `Cargada ${loaded}/${total}` : 'Sin notas'}
      </StatusPill>
      {isColumnPublishable(column) && (
        <span title={reason}>
          <Button type="button" variant="outline" size="xs" aria-label={needsAuthorization ? `${returned ? 'Reenviar' : 'Enviar'} ${label} a autorización` : `Publicar ${label}`} disabled={Boolean(reason)} onClick={() => onPublish(column)} className="min-h-11 md:min-h-6">
            {needsAuthorization ? (returned ? 'Reenviar' : 'Enviar') : 'Publicar'}
          </Button>
        </span>
      )}
    </div>
  );
}

export function GradeGridTable({ students, columns = NO_COLUMNS, mode = 'course', board, drafts = {}, statuses = {}, readOnly = false, onChange, onSettle, onRetry, onOpenStudent, onOpenCell, onPublish, finalBoardHref, circuit }) {
  'use no memo';
  const scrollRef = useRef(null);
  const [moreToRight, setMoreToRight] = useState(false);

  const boardMode = mode === 'board';
  const tableColumns = useMemo(
    () => boardMode ? buildBoardColumns() : [
      {
        id: 'student',
        header: 'Alumno',
        accessorFn: (row) => `${row.lastname}, ${row.name}`,
        sortingFn: (a, b) => a.original.lastname.localeCompare(b.original.lastname, 'es') || a.original.name.localeCompare(b.original.name, 'es'),
        enableSorting: true,
        meta: { sticky: 'left' },
        cell: ({ row, table: instance }) => {
          const { onOpenStudent } = instance.options.meta;
          const condition = GRID_CONDITION[row.original.condition];
          return (
            <div className="flex flex-col items-start gap-1">
              <div className="flex flex-wrap items-center gap-x-1.5 gap-y-1">
                <Button
                  variant="link"
                  size="inline"
                  type="button"
                  onClick={() => onOpenStudent(row.original.enrollmentId)}
                  className="text-left text-size-13 font-semibold leading-tight text-ink"
                  >
                  {`${row.original.lastname}, ${row.original.name}`}
                </Button>
                <RepeaterMark attemptNumber={row.original.attemptNumber} />
                <OtherCohortMark cohortCode={otherCohortCode(row.original, instance.options.meta.cohortReference)} />
              </div>
              {condition && <StatusPill tone={condition.tone} className="px-2 py-0.5">{condition.label}</StatusPill>}
              {pendingRequirementsText(row.original.pendingRequirements) && (
                <span className="text-size-12 text-ink-faint">{pendingRequirementsText(row.original.pendingRequirements)}</span>
              )}
            </div>
          );
        },
      },
      {
        id: 'condition',
        accessorFn: (row) => row.condition,
        filterFn: multiSelectFilter,
        enableColumnFilter: true,
        meta: { filterLabel: (value) => GRID_CONDITION[value]?.label ?? value },
      },
      ...columns.map((column) => ({
        id: gradeColumnKey(column.type, column.sequenceNumber),
        header: gradeColumnLabel(column),
        enableSorting: false,
        meta: { column },
        cell: ({ row, table: instance }) => {
          const { drafts, statuses, onChange, onSettle, onRetry } = instance.options.meta;
          const student = row.original;
          const key = draftKey(student.enrollmentId, column.type, column.sequenceNumber);
          const saved = findSavedCell(student, column);
          if (instance.options.meta.readOnly) {
            return <GradeReadCell label={gradeColumnLabel(column)} studentName={`${student.lastname}, ${student.name}`} cell={saved} onOpen={() => instance.options.meta.onOpenCell(student.enrollmentId, column)} />;
          }
          return (
            <GradeEntryCell
              label={gradeColumnLabel(column)}
              studentName={`${student.lastname}, ${student.name}`}
              saved={saved}
              draft={drafts[key]}
              status={statuses[key]}
              disabledReason={column.type === 'FINAL' ? FINAL_DISABLED_REASON : null}
              locked={isColumnLocked(column)}
              onChange={(text) => onChange(key, saved, { score: text })}
              onBlur={() => onSettle(key)}
              onRetry={() => onRetry(key)}
            />
          );
        },
      })),
      {
        id: 'finalScore',
        header: 'Nota final',
        enableSorting: false,
        meta: { sticky: 'right' },
        cell: ({ row }) => <b className="text-ink">{row.original.finalScore == null ? '—' : formatScore(row.original.finalScore)}</b>,
      },
    ],
    [columns, boardMode],
  );

  const cohortReference = useMemo(() => referenceCohort(students), [students]);

  const table = useReactTable({
    data: students,
    columns: tableColumns,
    getRowId: (row) => String(boardMode ? row.id : row.enrollmentId),
    meta: { drafts, statuses, readOnly, onChange, onSettle, onRetry, onOpenStudent, onOpenCell, board, cohortReference },
    state: { columnVisibility: boardMode ? {} : { condition: false } },
    initialState: { sorting: [{ id: 'student', desc: false }] },
    getCoreRowModel: getCoreRowModel(),
    getFilteredRowModel: getFilteredRowModel(),
    getSortedRowModel: getSortedRowModel(),
    getFacetedRowModel: getFacetedRowModel(),
    getFacetedUniqueValues: getFacetedUniqueValues(),
  });

  useEffect(() => {
    const node = scrollRef.current;
    if (!node) return undefined;
    const update = () => setMoreToRight(node.scrollWidth - node.clientWidth - node.scrollLeft > 6);
    update();
    node.addEventListener('scroll', update);
    window.addEventListener('resize', update);
    return () => {
      node.removeEventListener('scroll', update);
      window.removeEventListener('resize', update);
    };
  }, [columns.length, students.length, boardMode]);

  const filterColumn = table.getColumn(boardMode ? 'result' : 'condition');
  const filterLabels = boardMode ? BOARD_RESULT : GRID_CONDITION;
  const filterOptions = Array.from(filterColumn.getFacetedUniqueValues().entries())
    .map(([value, count]) => ({ value, count, label: filterLabels[value]?.label ?? value }))
    .sort((a, b) => a.label.localeCompare(b.label, 'es'));
  const sortDirection = table.getColumn('student').getIsSorted();
  const SortIcon = sortDirection === 'asc' ? ChevronUp : sortDirection === 'desc' ? ChevronDown : ChevronsUpDown;
  const rows = table.getRowModel().rows;

  return (
    <div className="relative min-w-0 max-w-full" data-board-grid={boardMode ? '' : undefined}>
      <div ref={scrollRef} className="max-h-[62vh] max-w-full overflow-auto rounded-card">
        <Table containerClassName="overflow-visible" className="w-max min-w-full border-separate border-spacing-0">
          <TableHeader className="bg-dialog-bg">
            <TableRow className="hover:bg-transparent">
              {table.getFlatHeaders().map((header) => {
                const sticky = header.column.columnDef.meta?.sticky;
                const isStudent = header.column.id === 'student';
                return (
                  <TableHead
                    key={header.id}
                    className={cn(
                      'sticky top-0 z-10 bg-dialog-bg px-1.5',
                      header.column.id !== 'student' && header.column.id !== 'finalScore' && header.column.columnDef.meta?.align !== 'left' && 'text-right',
                      sticky === 'left' && `${STICKY_LEFT} z-30`,
                      sticky === 'right' && `${STICKY_RIGHT} z-30 whitespace-normal`,
                    )}
                  >
                    {isStudent ? (
                      <div className="flex items-center gap-1">
                        <Button
                          type="button"
                          variant="ghost"
                          size="sm"
                          onClick={header.column.getToggleSortingHandler()}
                          className="min-h-11 gap-1 px-0 text-[length:inherit] font-[weight:inherit] uppercase hover:bg-transparent hover:text-foreground md:min-h-8"
                        >
                          Alumno
                          <SortIcon className="size-3.5" />
                        </Button>
                        {!boardMode && filterOptions.length > 1 && (
                          <ColumnFilter
                            label="Condición"
                            options={filterOptions}
                            selected={filterColumn.getFilterValue()}
                            onChange={(value) => filterColumn.setFilterValue(value)}
                          />
                        )}
                      </div>
                    ) : (
                      <div className={cn('flex flex-col gap-1', header.column.columnDef.meta?.align === 'left' ? 'items-start' : 'items-end')}>
                        {boardMode && header.column.id === 'result' ? (
                          <div className="flex items-center gap-1">
                            <span>{flexRender(header.column.columnDef.header, header.getContext())}</span>
                            {filterOptions.length > 1 && (
                              <ColumnFilter
                                label="Resultado"
                                options={filterOptions}
                                selected={filterColumn.getFilterValue()}
                                onChange={(value) => filterColumn.setFilterValue(value)}
                              />
                            )}
                          </div>
                        ) : (
                          <span>{flexRender(header.column.columnDef.header, header.getContext())}</span>
                        )}
                        {header.column.columnDef.meta?.column?.date && (
                          <span className="text-size-10-5 font-medium normal-case tracking-normal text-ink-faint">
                            {header.column.columnDef.meta.column.date.slice(8, 10)}/{header.column.columnDef.meta.column.date.slice(5, 7)}
                          </span>
                        )}
                        {!readOnly && header.column.columnDef.meta?.column && (
                          <PublishHeader
                            column={header.column.columnDef.meta.column}
                            students={students}
                            hasDrafts={hasColumnDrafts(drafts, header.column.columnDef.meta.column)}
                            boardHref={finalBoardHref}
                            circuit={circuit}
                            onPublish={onPublish}
                          />
                        )}
                      </div>
                    )}
                  </TableHead>
                );
              })}
            </TableRow>
          </TableHeader>
          <TableBody>
            {rows.map((row) => (
              <TableRow key={row.id} className="group">
                {row.getVisibleCells().map((cell) => {
                  const sticky = cell.column.columnDef.meta?.sticky;
                  return (
                    <TableCell
                      key={cell.id}
                      className={cn(
                        'border-t border-border px-1.5 py-1.5',
                        cell.column.id !== 'student' && cell.column.columnDef.meta?.align !== 'left' && 'text-right',
                        sticky === 'left' && STICKY_LEFT,
                        sticky === 'right' && STICKY_RIGHT,
                      )}
                    >
                      {flexRender(cell.column.columnDef.cell, cell.getContext())}
                    </TableCell>
                  );
                })}
              </TableRow>
            ))}
            {!rows.length && (
              <TableRow className="hover:bg-transparent">
                <TableCell colSpan={table.getVisibleLeafColumns().length} className="py-6 text-center text-ink-faint">
                  Ningún alumno con estos filtros.
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </div>
      <div
        aria-hidden="true"
        data-testid="overflow-indicator"
        className={cn(
          'pointer-events-none absolute inset-y-0 right-[56px] flex w-9 items-center justify-end rounded-r-card bg-dialog-bg pr-1 text-ink-soft shadow-(--sh-sticky-right) transition-opacity md:right-[72px]',
          moreToRight ? 'opacity-100' : 'opacity-0',
        )}
      >
        <ChevronRight className="size-5" />
      </div>
    </div>
  );
}
