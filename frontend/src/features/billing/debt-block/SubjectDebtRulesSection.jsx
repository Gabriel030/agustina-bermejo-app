import { useState } from 'react';
import { describeError } from '@/api/describeError';
import { EmptyState } from '@/components/EmptyState';
import { StatusPill } from '@/components/StatusPill';
import { DataTable } from '@/components/table/DataTable';
import { TableToolbar } from '@/components/table/TableToolbar';
import { Button } from '@/components/ui/button';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { toast } from '@/components/ui/toast-store';
import { SubjectDebtBlockFields, useSubjects } from '@/features/academic-structure';
import { useChangeSubjectDebtBlock } from '@/features/billing/hooks/useDebtBlock';
import { useCan } from '@/hooks/useCan';

const MAX_CAP = 120;
const REASON_MAX = 500;

const MODE_PILLS = {
  GENERAL: { label: 'Regla general', tone: 'neutral' },
  OWN_CAP: { label: 'Tope propio', tone: 'accent' },
  NEVER: { label: 'Nunca bloquea', tone: 'success' },
};

function modeOf(setting) {
  return setting?.mode ?? 'GENERAL';
}

function settingColumn(id, header, field) {
  return {
    id,
    header,
    accessorFn: (subject) => MODE_PILLS[modeOf(subject[field])].label,
    meta: { filterable: true, filterTitle: header.toLowerCase(), headerClassName: 'w-[22%]' },
    cell: ({ row }) => {
      const setting = row.original[field];
      const pill = MODE_PILLS[modeOf(setting)];
      return (
        <StatusPill tone={pill.tone}>
          {modeOf(setting) === 'OWN_CAP' ? `${pill.label}: ${setting.cap}` : pill.label}
        </StatusPill>
      );
    },
  };
}

function formOf(subject) {
  return {
    enrollmentDebtMode: modeOf(subject.enrollmentDebtBlock),
    enrollmentDebtCap: String(subject.enrollmentDebtBlock?.cap ?? 0),
    finalDebtMode: modeOf(subject.finalDebtBlock),
    finalDebtCap: String(subject.finalDebtBlock?.cap ?? 0),
  };
}

function settingOf(mode, cap) {
  return { mode, cap: mode === 'OWN_CAP' ? Number(cap) : undefined };
}

function isValidCap(mode, cap) {
  if (mode !== 'OWN_CAP') return true;
  const value = Number(cap);
  return cap !== '' && Number.isInteger(value) && value >= 0 && value <= MAX_CAP;
}

function EditRuleDialog({ subject, onClose }) {
  const change = useChangeSubjectDebtBlock();
  const [form, setForm] = useState(() => formOf(subject));
  const [reason, setReason] = useState('');
  const [error, setError] = useState('');

  async function save() {
    if (!isValidCap(form.enrollmentDebtMode, form.enrollmentDebtCap) || !isValidCap(form.finalDebtMode, form.finalDebtCap)) {
      setError(`El tope debe ser un número entero entre 0 y ${MAX_CAP}.`);
      return;
    }
    if (!reason.trim()) {
      setError('El motivo es obligatorio.');
      return;
    }
    setError('');
    try {
      await change.mutateAsync({
        subjectId: subject.id,
        payload: {
          enrollmentDebtBlock: settingOf(form.enrollmentDebtMode, form.enrollmentDebtCap),
          finalDebtBlock: settingOf(form.finalDebtMode, form.finalDebtCap),
          reason: reason.trim(),
        },
      });
      toast.success('Regla de la materia guardada');
      onClose();
    } catch (failure) {
      setError(describeError(failure).message);
    }
  }

  return (
    <Dialog open onOpenChange={(open) => !open && onClose()}>
      <DialogContent className="max-h-[90dvh] overflow-y-auto">
        <DialogHeader>
          <DialogTitle>Editar regla</DialogTitle>
          <DialogDescription>{subject.name}</DialogDescription>
        </DialogHeader>
        <SubjectDebtBlockFields state={form} onChange={(field, value) => setForm((current) => ({ ...current, [field]: value }))} />
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="subject-rule-reason" className="font-semibold">Motivo del cambio (obligatorio)</Label>
          <Textarea id="subject-rule-reason" rows={2} maxLength={REASON_MAX} value={reason} onChange={(event) => setReason(event.target.value)} />
          <p className="text-size-12 text-ink-faint">Queda en el registro de auditoría con el valor anterior y el nuevo.</p>
        </div>
        {error && <p role="alert" className="text-size-12 font-semibold text-danger">{error}</p>}
        <DialogFooter>
          <Button variant="outline" className="min-h-11" onClick={onClose}>Cancelar</Button>
          <Button className="min-h-11" loading={change.isPending} onClick={save}>Guardar regla</Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}

export function SubjectDebtRulesSection() {
  const canChange = useCan('billing.change_debt_block_rules');
  const query = useSubjects('ACTIVE');
  const [search, setSearch] = useState('');
  const [editing, setEditing] = useState(null);
  const needle = search.trim().toLowerCase();
  const subjects = (query.data ?? []).filter((subject) => `${subject.name} ${subject.code ?? ''}`.toLowerCase().includes(needle));

  const columns = [
    {
      id: 'name',
      header: 'Materia',
      accessorFn: (subject) => subject.name,
      meta: { rowHeader: true, cardTitle: true, headerClassName: 'w-[40%]' },
      cell: ({ row }) => <span className="font-bold text-ink">{row.original.name}</span>,
    },
    settingColumn('enrollment', 'Al anotarse', 'enrollmentDebtBlock'),
    settingColumn('final', 'Al rendir', 'finalDebtBlock'),
    ...(canChange
      ? [
          {
            id: 'actions',
            header: '',
            enableSorting: false,
            meta: { align: 'right', cardAction: true, headerClassName: 'w-[16%]' },
            cell: ({ row }) => (
              <Button
                variant="outline"
                size="sm"
                className="max-md:h-11 max-md:w-full"
                aria-label={`Editar regla de ${row.original.name}`}
                onClick={() => setEditing(row.original)}
              >
                Editar regla
              </Button>
            ),
          },
        ]
      : []),
  ];

  return (
    <section className="flex flex-col gap-3" aria-labelledby="subject-debt-rules-title">
      <h2 id="subject-debt-rules-title" className="font-heading text-size-15 font-semibold text-ink">Reglas por materia</h2>
      <TableToolbar search={search} onSearchChange={setSearch} searchLabel="Buscar materias" searchPlaceholder="Buscar materia" />
      <DataTable
        columns={columns}
        data={subjects}
        getRowId={(subject) => String(subject.id)}
        isLoading={query.isLoading}
        isError={query.isError}
        onRetry={query.refetch}
        errorMessage="No pudimos cargar las materias."
        caption="Reglas por materia"
        minWidth={640}
        emptyState={
          needle ? (
            <EmptyState variant="filtered" title="Ninguna materia coincide con la búsqueda" />
          ) : (
            <EmptyState title="Todavía no hay materias activas" />
          )
        }
      />
      {editing && <EditRuleDialog subject={editing} onClose={() => setEditing(null)} />}
    </section>
  );
}
