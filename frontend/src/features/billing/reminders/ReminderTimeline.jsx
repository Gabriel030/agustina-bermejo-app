import { useMemo, useState } from 'react';
import { EmptyState } from '@/components/EmptyState';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { Button } from '@/components/ui/button';
import { Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle } from '@/components/ui/sheet';
import { NoticeEditor } from './NoticeEditor';
import { MESSAGE_TYPES, MILESTONES, describeChannels, describeRepetition, describeTiming } from './reminderSchedule';

const milestoneLabel = (key) => MILESTONES.find((milestone) => milestone.key === key)?.label ?? key;

function buildColumns({ readOnly, onEdit, onRemove }) {
  const columns = [
    {
      id: 'rule',
      header: 'Regla',
      accessorFn: (notice) => MESSAGE_TYPES[notice.messageType].label,
      cell: ({ row }) => <span className="font-semibold text-ink">{MESSAGE_TYPES[row.original.messageType].label}</span>,
      meta: { cardTitle: true },
    },
    {
      id: 'milestone',
      header: 'Momento',
      accessorFn: (notice) => notice.milestone,
      cell: ({ row }) => milestoneLabel(row.original.milestone),
      meta: { filterable: true, filterTitle: 'momento', filterLabel: milestoneLabel },
    },
    {
      id: 'days',
      header: 'Días',
      accessorFn: (notice) => notice.offsetDays,
      cell: ({ row }) => (
        <span className="flex flex-col">
          <span>{describeTiming(row.original)}</span>
          {describeRepetition(row.original.repetition) && <span className="text-size-12 text-ink-soft">{describeRepetition(row.original.repetition)}</span>}
        </span>
      ),
    },
    {
      id: 'channel',
      header: 'Canal',
      accessorFn: (notice) => describeChannels(notice.channels),
      meta: { filterable: true, filterTitle: 'canal' },
    },
  ];
  if (readOnly) return columns;
  return [
    ...columns,
    {
      id: 'actions',
      header: '',
      enableSorting: false,
      cell: ({ row }) => {
        const label = MESSAGE_TYPES[row.original.messageType].label;
        return (
          <div className="flex justify-end gap-1">
            <Button variant="text" size="sm" aria-label={`Editar ${label}`} onClick={() => onEdit(row.original)}>
              Editar
            </Button>
            <Button variant="ghost-destructive" size="sm" aria-label={`Quitar ${label}`} onClick={() => onRemove(row.original)}>
              Quitar
            </Button>
          </div>
        );
      },
      meta: { align: 'right', hideInCard: false },
    },
  ];
}

export function ReminderTimeline({ notices, readOnly, editing, onEditingChange, onChange }) {
  const [search, setSearch] = useState('');

  const usedIssuance = notices.some((notice) => notice.messageType === 'ISSUANCE_NOTICE');
  const availableTypes = Object.keys(MESSAGE_TYPES).filter((type) => !(type === 'ISSUANCE_NOTICE' && usedIssuance));
  const editedNotice = editing && editing !== 'new' ? notices.find((notice) => notice.noticeKey === editing) : undefined;

  function save(notice) {
    const exists = notices.some((item) => item.noticeKey === notice.noticeKey);
    onChange(exists ? notices.map((item) => (item.noticeKey === notice.noticeKey ? notice : item)) : [...notices, notice]);
    onEditingChange(null);
  }

  const columns = useMemo(
    () =>
      buildColumns({
        readOnly,
        onEdit: (notice) => onEditingChange(notice.noticeKey),
        onRemove: (notice) => onChange(notices.filter((item) => item.noticeKey !== notice.noticeKey)),
      }),
    [readOnly, notices, onChange, onEditingChange],
  );

  const query = search.trim().toLowerCase();
  const rows = query ? notices.filter((notice) => MESSAGE_TYPES[notice.messageType].label.toLowerCase().includes(query)) : notices;
  const sorted = useMemo(() => [...rows].sort((a, b) => MILESTONES.findIndex((m) => m.key === a.milestone) - MILESTONES.findIndex((m) => m.key === b.milestone) || a.offsetDays - b.offsetDays), [rows]);

  const emptyState = query ? (
    <EmptyState variant="filtered" title="Ninguna regla coincide" description="Probá con otra búsqueda." />
  ) : (
    <EmptyState title="Esta política no tiene avisos" description="Agregá la primera regla para empezar a recordarle los pagos a los alumnos." />
  );

  return (
    <div className="flex flex-col gap-3">
      <TableToolbar search={search} onSearchChange={setSearch} searchLabel="Buscar regla" searchPlaceholder="Buscar regla" />
      <DataTable caption="Reglas de aviso" columns={columns} data={sorted} getRowId={(notice) => notice.noticeKey} minWidth={720} emptyState={emptyState} />
      <Sheet open={editing !== null && !readOnly} onOpenChange={(open) => !open && onEditingChange(null)}>
        <SheetContent className="flex w-full flex-col gap-4 overflow-auto sm:max-w-lg">
          <SheetHeader>
            <SheetTitle>{editedNotice ? 'Editar regla' : 'Nueva regla'}</SheetTitle>
            <SheetDescription>Cuándo y por qué canal se avisa a los alumnos.</SheetDescription>
          </SheetHeader>
          {editing !== null && <NoticeEditor key={editing} notice={editedNotice} availableTypes={availableTypes} onSave={save} onCancel={() => onEditingChange(null)} />}
        </SheetContent>
      </Sheet>
    </div>
  );
}
