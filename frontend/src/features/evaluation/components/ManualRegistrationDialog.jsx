import { useState } from 'react';
import { AlertCircle, Check, Lock } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { FieldError } from '@/components/FieldError';
import { Notice } from '@/components/Notice';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { Dialog, DialogContent, DialogDescription, DialogFooter, DialogHeader, DialogTitle } from '@/components/ui/dialog';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Textarea } from '@/components/ui/textarea';
import { useDebouncedValue } from '@/hooks/useDebouncedValue';
import { CANDIDATE_SEARCH_MIN_LENGTH, useManualRegistrationCandidates } from '../hooks/useExamBoardTribunal';
import { MANUAL_CHECK_LABEL, candidateDisplayName, candidateKey, manualRegistrationPayload } from '../lib/examBoardTribunal';

const REASON_MAX = 500;
const REASON_REQUIRED_MESSAGE = 'Escribí el motivo para poder inscribir.';
const STUDENT_REQUIRED_MESSAGE = 'Elegí al alumno que querés inscribir.';
const SEARCH_DEBOUNCE_MS = 300;
const INITIAL_FORM = { candidate: null, reason: '', skipPrerequisites: false, skipRegistrationWindow: false };

function CheckRow({ id, label, hint, checked, onChange }) {
  return (
    <label htmlFor={id} className="flex min-h-11 cursor-pointer items-center gap-3 rounded-control border border-border px-3 py-1">
      <Checkbox id={id} checked={checked} onCheckedChange={(value) => onChange(value === true)} />
      <span className="flex-1 text-size-14 text-ink">
        {label}
        <small className="block text-size-12-5 text-ink-soft">{hint}</small>
      </span>
    </label>
  );
}

function LockedRow({ label }) {
  return (
    <div className="flex min-h-11 items-start gap-3 rounded-control border border-border bg-neutral-bg px-3 py-2">
      <Lock aria-hidden="true" className="mt-0.5 size-4 shrink-0 text-ink-soft" />
      <span className="flex-1 text-size-14 text-ink">
        {label}
        <small className="block text-size-12-5 text-ink-soft">Siempre se controla.</small>
      </span>
    </div>
  );
}

function CandidateResults({ query, term, onPick }) {
  if (term.trim().length < CANDIDATE_SEARCH_MIN_LENGTH) return null;
  if (query.isLoading || query.isFetching) return <Skeleton className="h-11 w-full" />;
  if (query.isError) return <p role="alert" className="text-size-13 text-danger">No pudimos buscar alumnos. Probá de nuevo.</p>;
  const items = query.data?.items ?? [];
  if (items.length === 0) return <p role="status" className="text-size-13 text-ink-soft">No encontramos alumnos con ese nombre o DNI.</p>;
  return (
    <ul aria-label="Alumnos encontrados" className="flex flex-col gap-1">
      {items.map((candidate) => (
        <li key={candidateKey(candidate)}>
          <Button
            type="button"
            variant="row-card"
            size="row"
            className="min-h-11"
            disabled={candidate.alreadyRegistered}
            aria-label={`Elegir a ${candidateDisplayName(candidate)}, DNI ${candidate.dni}`}
            onClick={() => onPick(candidate)}
          >
            <span className="font-semibold text-ink">{candidateDisplayName(candidate)}</span>
            <span className="text-size-13 text-ink-soft">{`DNI ${candidate.dni} · ${candidate.programOrCourseName}`}</span>
            {candidate.alreadyRegistered && (
              <StatusPill tone="neutral" icon={null}>
                Ya inscripto
              </StatusPill>
            )}
          </Button>
        </li>
      ))}
    </ul>
  );
}

function StudentField({ boardId, candidate, onChange, error }) {
  const [term, setTerm] = useState('');
  const debounced = useDebouncedValue(term, SEARCH_DEBOUNCE_MS);
  const query = useManualRegistrationCandidates(boardId, debounced);

  if (candidate) {
    return (
      <div className="flex flex-col gap-1.5">
        <span className="text-size-14 font-medium text-ink">Alumno</span>
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-card bg-accent-soft px-3 py-2">
          <span className="flex flex-wrap items-center gap-x-2 text-size-14 text-ink">
            <Check className="size-4 text-primary" aria-hidden="true" />
            <span className="font-semibold">{candidateDisplayName(candidate)}</span>
            <span className="text-ink-soft">{`DNI ${candidate.dni} · ${candidate.programOrCourseName}`}</span>
          </span>
          <Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={() => onChange(null)}>
            Cambiar alumno
          </Button>
        </div>
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor="manual-student">
        Alumno <span aria-hidden="true" className="text-danger">*</span>
      </Label>
      <Input
        id="manual-student"
        type="search"
        className="min-h-11 md:min-h-8"
        value={term}
        placeholder="Buscar por nombre o DNI"
        autoComplete="off"
        aria-invalid={error ? 'true' : undefined}
        aria-describedby={error ? 'manual-student-error' : undefined}
        onChange={(event) => setTerm(event.target.value)}
      />
      <FieldError id="manual-student-error">{error}</FieldError>
      <CandidateResults
        query={query}
        term={term.trim() === '' ? '' : debounced}
        onPick={(picked) => {
          onChange(picked);
          setTerm('');
        }}
      />
    </div>
  );
}

export function ManualRegistrationDialog({ boardId, open, onClose, onSubmit, submitting, error }) {
  const [form, setForm] = useState(INITIAL_FORM);
  const [showErrors, setShowErrors] = useState(false);
  const reasonMissing = form.reason.trim() === '';
  const studentMissing = !form.candidate;
  const skipped = [form.skipPrerequisites && MANUAL_CHECK_LABEL.PREREQUISITES, form.skipRegistrationWindow && MANUAL_CHECK_LABEL.REGISTRATION_WINDOW].filter(Boolean);

  function change(changes) {
    setForm((current) => ({ ...current, ...changes }));
  }

  async function submit() {
    setShowErrors(true);
    if (reasonMissing || studentMissing) return;
    const saved = await onSubmit(manualRegistrationPayload(form));
    if (saved) {
      setForm(INITIAL_FORM);
      setShowErrors(false);
    }
  }

  return (
    <Dialog open={open} onOpenChange={(isOpen) => !isOpen && !submitting && onClose()}>
      <DialogContent>
        <DialogHeader>
          <DialogTitle>Inscribir a mano</DialogTitle>
          <DialogDescription>Para anotar a un alumno que el sistema no deja inscribir solo.</DialogDescription>
        </DialogHeader>
        <StudentField boardId={boardId} candidate={form.candidate} onChange={(candidate) => change({ candidate })} error={showErrors && studentMissing ? STUDENT_REQUIRED_MESSAGE : null} />
        <fieldset className="flex flex-col gap-2">
          <legend className="mb-1 text-size-14 font-medium text-ink">Controles que se omiten</legend>
          <CheckRow id="manual-skip-prerequisites" label={MANUAL_CHECK_LABEL.PREREQUISITES} hint="Se registra que se omitió." checked={form.skipPrerequisites} onChange={(value) => change({ skipPrerequisites: value })} />
          <CheckRow id="manual-skip-window" label={MANUAL_CHECK_LABEL.REGISTRATION_WINDOW} hint="Permite inscribir con la inscripción cerrada." checked={form.skipRegistrationWindow} onChange={(value) => change({ skipRegistrationWindow: value })} />
          <LockedRow label="Deuda" />
          <LockedRow label="Máximo de intentos" />
        </fieldset>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor="manual-reason">
            Motivo <span aria-hidden="true" className="text-danger">*</span>
          </Label>
          <Textarea
            id="manual-reason"
            rows={3}
            maxLength={REASON_MAX}
            placeholder="Ej. Presentó la constancia fuera de término"
            value={form.reason}
            aria-invalid={showErrors && reasonMissing ? 'true' : undefined}
            aria-describedby="manual-reason-hint manual-reason-error"
            onChange={(event) => change({ reason: event.target.value })}
          />
          <FieldError id="manual-reason-error">{showErrors && reasonMissing ? REASON_REQUIRED_MESSAGE : null}</FieldError>
          <p id="manual-reason-hint" className="text-size-12 text-ink-faint">Queda registrado con tu nombre, la fecha y los controles omitidos.</p>
        </div>
        <p className="text-size-12-5 text-ink-soft">{skipped.length > 0 ? `Se omitirán: ${skipped.join(', ')}.` : 'No se omite ningún control.'}</p>
        {error && (
          <Notice tone="danger" role="alert" icon={AlertCircle}>
            {describeError(error).message}
          </Notice>
        )}
        <DialogFooter>
          <Button variant="outline" disabled={submitting} onClick={onClose} className="min-h-11 md:min-h-8">
            Cancelar
          </Button>
          <Button variant="primary" loading={submitting} onClick={submit} className="min-h-11 md:min-h-8">
            Inscribir
          </Button>
        </DialogFooter>
      </DialogContent>
    </Dialog>
  );
}
