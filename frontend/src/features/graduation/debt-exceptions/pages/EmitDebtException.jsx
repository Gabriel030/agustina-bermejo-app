import { useRef, useState } from 'react';
import { toast } from '@/components/ui/toast-store';
import { TriangleAlert } from 'lucide-react';
import { apiFetchBlob } from '@/api/client';
import { describeError } from '@/api/describeError';
import { PageContainer } from '@/components/PageContainer';
import { Card } from '@/components/Card';
import { InfoTip } from '@/components/InfoTip';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { Label } from '@/components/ui/label';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { Textarea } from '@/components/ui/textarea';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select';
import { StudentPicker } from '@/features/graduation/debt-exceptions/components/StudentPicker';
import { IssuedDebtExceptionsTable } from '@/features/graduation/debt-exceptions/components/IssuedDebtExceptionsTable';
import { IssuedDebtException } from '@/features/graduation/debt-exceptions/components/IssuedDebtException';
import { useIssueDebtException } from '@/features/graduation/debt-exceptions/hooks/useDebtExceptions';
import { saveBlob } from '@/features/graduation/certificates/lib/saveBlob';
import {
  DEFAULT_DOCUMENT_TYPE,
  DEFAULT_VALIDITY_DAYS,
  DOCUMENT_TYPES,
  QUICK_VALIDITY_DAYS,
  REASON_MAX_LENGTH,
  REASON_MIN_LENGTH,
  buildRequest,
  canSubmit,
  sanitizeReason,
} from '@/features/graduation/debt-exceptions/lib/debtException';

const FIELD_LABEL = 'text-size-12 font-semibold text-ink-soft';

function initialForm() {
  return { student: null, documentType: DEFAULT_DOCUMENT_TYPE, reason: '', validityDays: DEFAULT_VALIDITY_DAYS };
}

function ReasonField({ value, onChange, disabled }) {
  return (
    <div className="flex flex-col gap-2">
      <div className="flex items-center gap-1">
        <Label htmlFor="debt-exception-reason" className={FIELD_LABEL}>
          Motivo de la excepción
        </Label>
        <InfoTip label="Sobre el motivo">Es obligatorio y necesita al menos {REASON_MIN_LENGTH} caracteres. Queda registrado en Auditoría.</InfoTip>
      </div>
      <Textarea
        id="debt-exception-reason"
        rows={3}
        className="min-h-24"
        value={value}
        maxLength={REASON_MAX_LENGTH}
        disabled={disabled}
        onChange={(event) => onChange(sanitizeReason(event.target.value))}
      />
    </div>
  );
}

function ValidityField({ value, onChange, disabled }) {
  return (
    <div className="flex flex-col gap-2">
      <span id="debt-exception-days-label" className={FIELD_LABEL}>
        Vence en
      </span>
      <RadioGroup
        aria-labelledby="debt-exception-days-label"
        className="grid grid-cols-3 gap-2"
        value={value}
        disabled={disabled}
        onValueChange={onChange}
      >
        {QUICK_VALIDITY_DAYS.map((days) => (
          <Label
            key={days}
            htmlFor={`debt-exception-days-${days}`}
            className="flex min-h-11 cursor-pointer items-center gap-2 rounded-control border border-border bg-surface px-3 text-size-13 font-semibold text-ink has-data-[state=checked]:border-primary has-data-[state=checked]:bg-accent-soft"
          >
            <RadioGroupItem id={`debt-exception-days-${days}`} value={String(days)} />
            {days} días
          </Label>
        ))}
      </RadioGroup>
    </div>
  );
}

function DeniedNotice() {
  return (
    <Notice tone="warning" role="status" title="No tenés permiso para emitir por excepción.">
      Pedíselo a un Director.
    </Notice>
  );
}

export function EmitDebtException() {
  const [form, setForm] = useState(initialForm);
  const [issued, setIssued] = useState(null);
  const [denied, setDenied] = useState(false);
  const [downloading, setDownloading] = useState(false);
  const [downloaded, setDownloaded] = useState(false);
  const submitting = useRef(false);
  const issue = useIssueDebtException();

  const patch = (changes) => setForm((current) => ({ ...current, ...changes }));
  const ready = canSubmit(form);

  async function submit(event) {
    event.preventDefault();
    if (!ready || issue.isPending || submitting.current) return;
    submitting.current = true;
    try {
      setIssued(await issue.mutateAsync(buildRequest(form)));
    } catch (error) {
      if (error?.status === 403) setDenied(true);
      else toast.error(describeError(error).message);
    } finally {
      submitting.current = false;
    }
  }

  async function download() {
    setDownloading(true);
    try {
      const { blob, filename } = await apiFetchBlob(`/document-debt-exceptions/${issued.id}/pdf`);
      saveBlob(blob, filename);
      setDownloaded(true);
    } catch (error) {
      if (error?.status === 403) setDenied(true);
      else toast.error(describeError(error).message);
    } finally {
      setDownloading(false);
    }
  }

  function issueAnother() {
    issue.reset();
    setIssued(null);
    setDownloaded(false);
    setForm(initialForm());
  }

  return (
    <PageContainer
      title="Emitir por excepción"
      description="Permite emitir una constancia a un alumno con deuda, una sola vez."
      titleHelp={<InfoTip label="Sobre las excepciones">Para alumnos que no están al día con los pagos. Disponible solo para Administrativo y Director.</InfoTip>}
    >
      <Card className="flex flex-col gap-5 p-4 md:p-6">
        {denied ? (
          <DeniedNotice />
        ) : issued ? (
          <IssuedDebtException exception={issued} downloading={downloading} downloaded={downloaded} onDownload={download} onIssueAnother={issueAnother} />
        ) : (
          <form className="flex flex-col gap-5" onSubmit={submit} noValidate>
            <StudentPicker student={form.student} onChange={(student) => patch({ student })} disabled={issue.isPending} />
            <div className="flex flex-col gap-2">
              <Label htmlFor="debt-exception-type" className={FIELD_LABEL}>
                Constancia
              </Label>
              <Select value={form.documentType} onValueChange={(documentType) => patch({ documentType })} disabled={issue.isPending}>
                <SelectTrigger id="debt-exception-type" className="min-h-11 w-full">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {DOCUMENT_TYPES.map((type) => (
                    <SelectItem key={type.value} value={type.value} className="min-h-11">
                      {type.label}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
            </div>
            <ReasonField value={form.reason} onChange={(reason) => patch({ reason })} disabled={issue.isPending} />
            <ValidityField value={form.validityDays} onChange={(validityDays) => patch({ validityDays })} disabled={issue.isPending} />
            <Notice tone="warning" icon={TriangleAlert}>
              Se puede usar una sola vez. Queda registrada de forma destacada en Auditoría.
            </Notice>
            <div className="flex flex-col gap-2 sm:flex-row sm:justify-end">
              <Button type="submit" variant="primary" className="min-h-11" disabled={!ready} loading={issue.isPending}>
                Emitir por excepción
              </Button>
            </div>
          </form>
        )}
      </Card>
      <IssuedDebtExceptionsTable />
    </PageContainer>
  );
}
