import { useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import { Card } from '@/components/Card';
import { ChangesBar } from '@/components/ChangesBar';
import { ChangesTable } from '@/components/ChangesTable';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { toast } from '@/components/ui/toast-store';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useCan } from '@/hooks/useCan';
import { inboxPath } from '../authorization/authorizationRequests';
import { useExamRightVersions, useSubmitExamRight } from '../hooks/useExamRight';
import { VersionHistory } from '../reminders/VersionHistory';
import { MAX_FREE_MONTHS, describeExamRight, freeMonthsError } from './examRight';

const STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

const OFF = { issuanceEnabled: false, freeMonths: 0 };

function todayIso() {
  return new Date().toLocaleDateString('en-CA');
}

function statusOf(current) {
  if (!current) return { label: 'Sin configurar', tone: 'neutral' };
  return current.values.issuanceEnabled ? { label: 'Vigente', tone: 'success' } : { label: 'Desactivada', tone: 'neutral' };
}

function RuleCard({ current, canPropose, onEdit, blocked }) {
  const values = current?.values ?? OFF;
  const status = statusOf(current);
  return (
    <Card className="flex flex-col gap-3 p-5">
      <div className="flex flex-wrap items-center gap-2">
        <h2 className="flex-1 text-size-16 font-semibold text-ink">{describeExamRight(values)}</h2>
        <StatusPill tone={status.tone}>{status.label}</StatusPill>
      </div>
      <p className="text-size-13 text-ink-soft">
        {values.issuanceEnabled
          ? 'Solo para quien sigue pagando cuota. Se cuenta desde que aprueba la cursada; después se cobra, aunque queden llamados.'
          : 'Hoy el derecho de examen solo se carga a mano.'}
      </p>
      {canPropose ? (
        <Button variant="primary" className="min-h-11 self-start" disabled={blocked} onClick={onEdit}>
          {current ? 'Cambiar regla' : 'Configurar'}
        </Button>
      ) : (
        <p className="text-size-13 text-ink-faint">Podés ver la regla, pero no cambiarla.</p>
      )}
      <p className="text-size-12 text-ink-faint">El monto sale de la solapa Precios. El vencimiento de la regularidad no cambia.</p>
    </Card>
  );
}

function EditStep({ draft, base, onChange, onBack, onDiscard, onReview }) {
  const error = freeMonthsError(draft);
  const changed = draft.issuanceEnabled !== base.issuanceEnabled || Number(draft.freeMonths) !== base.freeMonths;
  return (
    <div className="flex flex-col gap-4">
      <Button variant="link" size="inline" className="min-h-11 self-start" onClick={onBack}>
        <ArrowLeft className="h-4 w-4" /> Volver
      </Button>
      <Stepper pasos={STEPS} pasoActual="changes" pasosVisitados={['changes']} />
      <Card className="flex flex-col gap-4 p-5">
        <Label htmlFor="exam-right-enabled" className="flex min-h-11 items-center gap-3">
          <Checkbox
            id="exam-right-enabled"
            checked={draft.issuanceEnabled}
            onCheckedChange={(checked) => onChange({ issuanceEnabled: checked === true })}
          />
          Emitir el derecho de examen al inscribirse a una mesa
        </Label>
        <div className="flex max-w-xs flex-col gap-1.5">
          <Label htmlFor="exam-right-months" className="font-semibold">Meses sin costo desde que aprueba la cursada</Label>
          <Input
            id="exam-right-months"
            type="number"
            min={0}
            max={MAX_FREE_MONTHS}
            value={draft.freeMonths}
            aria-invalid={!!error}
            aria-describedby="exam-right-months-help"
            onChange={(event) => onChange({ freeMonths: event.target.value })}
          />
          {error && <p className="text-size-12 font-medium text-danger">{error}</p>}
        </div>
        <p id="exam-right-months-help" className="text-size-12 text-ink-faint">
          0 = se cobra siempre. El plazo vale para quien sigue pagando cuota; quien ya no la paga abona el derecho en cada inscripción.
        </p>
      </Card>
      <ChangesBar
        changeCount={changed ? 1 : 0}
        blockedReason={error ? 'Corregí los campos marcados para poder revisar' : undefined}
        info="Primero revisás qué cambia y después confirmás."
        onDiscard={onDiscard}
        onReview={() => !error && onReview()}
      />
    </div>
  );
}

function ConfirmStep({ base, draft, direct, onBack, onSubmit, saving, errors }) {
  const [reason, setReason] = useState('');
  const next = { issuanceEnabled: draft.issuanceEnabled, freeMonths: Number(draft.freeMonths) };
  return (
    <div className="flex flex-col gap-4">
      <Stepper pasos={STEPS} pasoActual="confirm" pasosVisitados={['changes', 'confirm']} onStepClick={(key) => key === 'changes' && onBack()} />
      <Card className="flex flex-col gap-4 p-5">
        <ChangesTable
          rows={[{ key: 'rule', label: 'Al inscribirse a la mesa', today: describeExamRight(base), next: describeExamRight(next), difference: 'Cambia' }]}
        />
        <p className="text-size-13 text-ink-soft">Rige para las inscripciones a mesa hechas desde que se apruebe. Los cargos ya emitidos no cambian.</p>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="exam-right-reason" className="font-semibold">Motivo del cambio (obligatorio)</Label>
          <Textarea id="exam-right-reason" rows={2} maxLength={1000} value={reason} onChange={(event) => setReason(event.target.value)} />
        </div>
        {errors.map((message) => (
          <p key={message} role="alert" className="text-size-13 font-medium text-danger">{message}</p>
        ))}
      </Card>
      <div className="flex flex-wrap justify-end gap-2">
        <Button variant="outline" className="min-h-11" onClick={onBack}>Volver</Button>
        <Button variant="primary" className="min-h-11" loading={saving} disabled={!reason.trim()} onClick={() => onSubmit(next, reason.trim())}>
          {direct ? 'Publicar' : 'Enviar al ADMIN'}
        </Button>
      </div>
    </div>
  );
}

export function ExamRightTab({ pricesMissing, onShowPrices }) {
  const { roleBase } = useActiveRole();
  const versions = useExamRightVersions();
  const submit = useSubmitExamRight();
  const canPropose = useCan('billing.propose_price_change');
  const direct = useCan('billing.apply_pricing_and_configuration_without_approval');
  const decides = useCan('billing.decide_authorization_request');
  const [draft, setDraft] = useState(null);
  const [step, setStep] = useState('changes');
  const [errors, setErrors] = useState([]);

  if (versions.isLoading) return <Skeleton className="h-40" />;
  if (versions.isError) return <LoadErrorState error={versions.error} onRetry={versions.refetch} resource="la regla del derecho de examen" bare />;

  const current = versions.data.find((version) => version.status === 'EFFECTIVE') ?? null;
  const pending = versions.data.find((version) => version.status === 'PROPOSED') ?? null;
  const base = current?.values ?? OFF;

  function close() {
    setDraft(null);
    setStep('changes');
    setErrors([]);
  }

  async function send(values, changeReason) {
    setErrors([]);
    try {
      const result = await submit.mutateAsync({ values, changeReason, effectiveFrom: todayIso() });
      toast.success(result?.authorizationRequestId != null ? 'Propuesta enviada al ADMIN' : 'Regla publicada');
      close();
    } catch (error) {
      setErrors(error.violations?.length ? error.violations.map((violation) => violation.message) : [error.message]);
    }
  }

  if (draft && step === 'confirm') {
    return (
      <ConfirmStep base={base} draft={draft} direct={direct} errors={errors} saving={submit.isPending} onBack={() => setStep('changes')} onSubmit={send} />
    );
  }
  if (draft) {
    return (
      <EditStep
        draft={draft}
        base={base}
        onChange={(patch) => setDraft((previous) => ({ ...previous, ...patch }))}
        onBack={close}
        onDiscard={() => setDraft({ ...base })}
        onReview={() => setStep('confirm')}
      />
    );
  }

  return (
    <div className="flex flex-col gap-4">
      {pending && (
        <Notice tone="warning" role="status">
          {decides ? `${pending.proposedByName ?? 'Alguien'} propuso ` : 'Hay una propuesta esperando al ADMIN: '}
          <b>{describeExamRight(pending.values)}</b>.{' '}
          {decides ? <Link className="font-semibold underline" to={inboxPath(roleBase)}>Ver en Aprobaciones</Link> : 'Hasta que se resuelva no se puede proponer otro cambio.'}
        </Notice>
      )}
      {pricesMissing > 0 && (
        <Notice tone="warning" role="status">
          <b>{pricesMissing === 1 ? '1 carrera sin precio' : `${pricesMissing} carreras sin precio`} de derecho de examen.</b> Sus alumnos no van a poder inscribirse cuando corresponda cobrar.{' '}
          <Button variant="link" size="inline" onClick={onShowPrices}>Ver en Precios</Button>
        </Notice>
      )}
      <RuleCard current={current} canPropose={canPropose} blocked={!!pending} onEdit={() => setDraft({ ...base })} />
      <div className="flex flex-col gap-2">
        <h2 className="text-size-16 font-semibold text-ink">Historial</h2>
        <VersionHistory versions={versions.data} />
      </div>
    </div>
  );
}
