import { useMemo, useState } from 'react';
import { BookOpen, FileCheck2 } from 'lucide-react';
import { toast } from '@/components/ui/toast-store';
import { Card } from '@/components/Card';
import { ChangesBar } from '@/components/ChangesBar';
import { ChangesTable } from '@/components/ChangesTable';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { InfoTip } from '@/components/InfoTip';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { Switch } from '@/components/ui/switch';
import { Textarea } from '@/components/ui/textarea';
import { useChangeDebtBlockRule, useDebtBlockRules } from '@/features/billing/hooks/useDebtBlock';
import { SubjectDebtRulesSection } from './SubjectDebtRulesSection';
import { COUNTABLE_INVOICE_TYPES, DEBT_BLOCK_CONTEXTS, describeCountedTypes, describeRule } from './debtBlockLabels';

const STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

const MAX_CAP = 120;

const TITLE_HELP = (
  <InfoTip label="Qué es el bloqueo por deuda">
    Define cuántos documentos vencidos puede tener un alumno antes de que se le bloquee anotarse a materias o rendir finales. Cada materia puede tener su propia regla.
  </InfoTip>
);

function draftOf(rule) {
  return {
    blocks: rule.blocks,
    cap: String(rule.maxOverdueDocuments),
    types: [...(rule.countedInvoiceTypes ?? [])],
  };
}

function capError(draft) {
  if (!draft.blocks) return null;
  const cap = Number(draft.cap);
  if (draft.cap === '' || !Number.isInteger(cap) || cap < 0 || cap > MAX_CAP) {
    return `Ingresá un número entero entre 0 y ${MAX_CAP}.`;
  }
  return null;
}

function payloadOf(draft, reason) {
  return {
    blocks: draft.blocks,
    maxOverdueDocuments: Number(draft.cap),
    countedInvoiceTypes: draft.types,
    reason,
  };
}

function isChanged(rule, draft) {
  const original = draftOf(rule);
  return (
    original.blocks !== draft.blocks ||
    original.cap !== draft.cap ||
    [...original.types].sort().join() !== [...draft.types].sort().join()
  );
}

const CONTEXT_ICONS = { SUBJECT_ENROLLMENT: BookOpen, FINAL_EXAM: FileCheck2 };

const DISABLED_EXPLANATIONS = {
  SUBJECT_ENROLLMENT: 'Con el bloqueo desactivado, cualquier alumno puede anotarse a materias aunque tenga documentos vencidos.',
  FINAL_EXAM: 'Con el bloqueo desactivado, cualquier alumno puede inscribirse a una mesa de examen final aunque tenga documentos vencidos.',
};

const SCOPE_OPTIONS = [
  { value: 'ALL', title: 'Todo documento vencido', description: 'Cuenta cualquier documento impago que ya venció.' },
  { value: 'SOME', title: 'Solo algunos tipos', description: 'Cuenta únicamente los tipos que elijas.' },
];

function ContextCard({ context, draft, onChange }) {
  const idBase = `debt-block-${context.key}`;
  const error = capError(draft);
  const scope = draft.types.length === 0 ? 'ALL' : 'SOME';
  const ContextIcon = CONTEXT_ICONS[context.key];

  function toggleType(type, checked) {
    onChange({ types: checked ? [...draft.types, type] : draft.types.filter((item) => item !== type) });
  }

  return (
    <Card className="flex flex-col gap-5 p-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex min-w-0 items-center gap-3">
          <span className="flex size-10 shrink-0 items-center justify-center rounded-control bg-accent-soft text-primary" aria-hidden="true">
            <ContextIcon className="size-5" />
          </span>
          <div className="min-w-0">
            <h2 className="text-size-16 font-semibold text-ink">{context.label}</h2>
            <p className="text-size-13 text-ink-faint">{context.subtitle}</p>
          </div>
        </div>
        <label htmlFor={`${idBase}-blocks`} className="flex min-h-11 cursor-pointer items-center gap-3">
          <Switch id={`${idBase}-blocks`} checked={draft.blocks} onCheckedChange={(blocks) => onChange({ blocks })} />
          <span className="min-w-24 text-size-14 font-semibold text-ink">{draft.blocks ? 'Activado' : 'Desactivado'}</span>
          <span className="sr-only">Bloquear la inscripción cuando hay documentos vencidos</span>
        </label>
      </div>
      {draft.blocks ? (
        <>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor={`${idBase}-cap`} className="font-semibold">Documentos vencidos permitidos</Label>
            <div className="flex items-center gap-2">
              <Input
                id={`${idBase}-cap`}
                type="number"
                inputMode="numeric"
                min="0"
                max={MAX_CAP}
                className="w-24"
                aria-invalid={error ? 'true' : undefined}
                aria-describedby={`${idBase}-cap-hint`}
                value={draft.cap}
                onChange={(event) => onChange({ cap: event.target.value })}
              />
              <span className="text-size-13 text-ink-soft">documentos</span>
              <InfoTip label="Cómo se cuenta el tope">Con 0 hay que estar al día. Con exactamente el tope se permite; con más, se rechaza.</InfoTip>
            </div>
            {error ? (
              <p id={`${idBase}-cap-hint`} role="alert" className="text-size-12 font-semibold text-danger">{error}</p>
            ) : (
              <p id={`${idBase}-cap-hint`} className="text-size-12 text-ink-faint">Entre 0 y {MAX_CAP}</p>
            )}
          </div>
          <fieldset className="flex flex-col gap-2">
            <legend className="mb-1 text-size-14 font-semibold text-ink">Qué documentos cuentan</legend>
            <RadioGroup
              value={scope}
              onValueChange={(value) => onChange({ types: value === 'ALL' ? [] : ['MONTHLY_INSTALLMENT'] })}
              aria-label="Qué documentos cuentan"
              className="grid gap-3 sm:grid-cols-2"
            >
              {SCOPE_OPTIONS.map((option) => (
                <Label
                  key={option.value}
                  htmlFor={`${idBase}-${option.value.toLowerCase()}`}
                  className="flex min-h-11 cursor-pointer items-start gap-3 rounded-card border border-border px-3 py-3 has-data-[state=checked]:border-primary has-data-[state=checked]:bg-accent-soft"
                >
                  <RadioGroupItem id={`${idBase}-${option.value.toLowerCase()}`} value={option.value} className="mt-0.5" />
                  <span className="flex flex-col gap-0.5">
                    <span className="text-size-14 font-semibold text-ink">{option.title}</span>
                    <span className="text-size-12 font-normal text-ink-faint">{option.description}</span>
                  </span>
                </Label>
              ))}
            </RadioGroup>
            {scope === 'SOME' && (
              <div className="grid gap-1 sm:grid-cols-2">
                {COUNTABLE_INVOICE_TYPES.map((type) => (
                  <Label key={type.key} htmlFor={`${idBase}-${type.key}`} className="flex min-h-11 items-center gap-3 font-normal">
                    <Checkbox
                      id={`${idBase}-${type.key}`}
                      checked={draft.types.includes(type.key)}
                      onCheckedChange={(checked) => toggleType(type.key, checked === true)}
                    />
                    {type.label}
                  </Label>
                ))}
              </div>
            )}
          </fieldset>
        </>
      ) : (
        <p className="text-size-13 text-ink-soft">{DISABLED_EXPLANATIONS[context.key]}</p>
      )}
    </Card>
  );
}

function ConfirmStep({ rules, drafts, changedKeys, reason, onReason, onBack, onSave, saving }) {
  const rows = changedKeys.flatMap((key) => {
    const context = DEBT_BLOCK_CONTEXTS.find((item) => item.key === key);
    const rule = rules[key];
    const draft = drafts[key];
    const nextRule = { blocks: draft.blocks, maxOverdueDocuments: Number(draft.cap), countedInvoiceTypes: draft.types };
    return [
      { key: `${key}-rule`, label: context.label, today: describeRule(rule), next: describeRule(nextRule), difference: 'Cambia' },
      ...(draft.blocks
        ? [{ key: `${key}-types`, label: `${context.label}: qué cuenta`, today: describeCountedTypes(rule.countedInvoiceTypes), next: describeCountedTypes(draft.types), difference: 'Cambia' }]
        : []),
    ];
  });
  return (
    <div className="flex flex-col gap-4">
      <Stepper pasos={STEPS} pasoActual="confirm" pasosVisitados={['changes', 'confirm']} onStepClick={(key) => key === 'changes' && onBack()} />
      <Card className="flex flex-col gap-4 p-5">
        <h2 className="text-size-16 font-semibold text-ink">Confirmá los cambios</h2>
        <ChangesTable rows={rows} />
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="debt-block-reason" className="font-semibold">Motivo del cambio (obligatorio)</Label>
          <Textarea
            id="debt-block-reason"
            rows={2}
            maxLength={500}
            placeholder="Ej.: Acuerdo del consejo del 11 de diciembre"
            value={reason}
            onChange={(event) => onReason(event.target.value)}
          />
          <p className="text-size-12 text-ink-faint">Queda en el registro de auditoría con el valor anterior y el nuevo.</p>
        </div>
      </Card>
      <div className="flex flex-wrap justify-end gap-2">
        <Button variant="outline" className="min-h-11" onClick={onBack}>Volver</Button>
        <Button className="min-h-11" loading={saving} disabled={!reason.trim()} onClick={onSave}>Guardar regla</Button>
      </div>
    </div>
  );
}

export function DebtBlockRulesPage() {
  const query = useDebtBlockRules();
  const change = useChangeDebtBlockRule();
  const [edits, setEdits] = useState({});
  const [step, setStep] = useState('changes');
  const [reason, setReason] = useState('');

  const rules = useMemo(() => Object.fromEntries((query.data ?? []).map((rule) => [rule.context, rule])), [query.data]);

  if (query.isLoading) {
    return <PageContainer title="Bloqueo por deuda"><Skeleton rows={4} /></PageContainer>;
  }
  if (query.isError) {
    return (
      <PageContainer title="Bloqueo por deuda">
        <LoadErrorState error={query.error} resource="las reglas de bloqueo por deuda" onRetry={() => query.refetch()} distinguishForbidden />
      </PageContainer>
    );
  }

  const drafts = Object.fromEntries(DEBT_BLOCK_CONTEXTS.map((context) => [context.key, edits[context.key] ?? draftOf(rules[context.key])]));
  const changedKeys = DEBT_BLOCK_CONTEXTS.map((context) => context.key).filter((key) => isChanged(rules[key], drafts[key]));
  const invalid = changedKeys.some((key) => capError(drafts[key]));
  const notEffective = (query.data ?? []).some((rule) => !rule.effective);

  function update(key, patch) {
    setEdits((current) => ({ ...current, [key]: { ...drafts[key], ...patch } }));
  }

  function discardAll() {
    setEdits({});
  }

  async function save() {
    try {
      for (const key of changedKeys) {
        await change.mutateAsync({ context: key, payload: payloadOf(drafts[key], reason.trim()) });
      }
      toast.success('Regla de bloqueo por deuda guardada');
      setEdits({});
      setReason('');
      setStep('changes');
    } catch {
      toast.error('No se pudo guardar la regla. Revisá los datos e intentá de nuevo.');
    }
  }

  return (
    <PageContainer
      title="Bloqueo por deuda"
      titleHelp={TITLE_HELP}
      description="Regla general para anotarse a materias y rendir finales. Cada materia puede tener su propia regla. Solo rige con facturación completa."
    >
      {notEffective && (
        <Notice tone="warning" role="status">
          La facturación no está en modo completo: estas reglas se guardan pero hoy no bloquean ninguna inscripción.
        </Notice>
      )}
      {step === 'confirm' ? (
        <ConfirmStep
          rules={rules}
          drafts={drafts}
          changedKeys={changedKeys}
          reason={reason}
          onReason={setReason}
          onBack={() => setStep('changes')}
          onSave={save}
          saving={change.isPending}
        />
      ) : (
        <div className="flex flex-col gap-4">
          {changedKeys.length > 0 && <Stepper pasos={STEPS} pasoActual="changes" pasosVisitados={['changes']} />}
          {DEBT_BLOCK_CONTEXTS.map((context) => (
            <ContextCard key={context.key} context={context} draft={drafts[context.key]} onChange={(patch) => update(context.key, patch)} />
          ))}
          <ChangesBar
            changeCount={changedKeys.length}
            blockedReason={invalid ? 'Corregí los campos marcados para poder revisar' : undefined}
            info="Primero revisás qué cambia y después confirmás con un motivo."
            onDiscard={discardAll}
            onReview={() => !invalid && setStep('confirm')}
          />
          <SubjectDebtRulesSection />
        </div>
      )}
    </PageContainer>
  );
}
