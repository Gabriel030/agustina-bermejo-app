import { useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { newIdempotencyKey } from '@/api/idempotencyKey';
import { Card } from '@/components/Card';
import { DatePicker } from '@/components/DatePicker';
import { EmptyState } from '@/components/EmptyState';
import { FieldError } from '@/components/FieldError';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Skeleton } from '@/components/Skeleton';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { toast } from '@/components/ui/toast-store';
import { useRoleBasePath } from '@/features/academic-structure';
import { useCreateAdHocCharge, useOfferingSubjects } from '@/features/billing/ad-hoc-charge/useCreateAdHocCharge';
import { AMOUNT_ERROR_MESSAGES, formatAmountEsAr, parseAmountInput } from '@/features/billing/components/cashAmount';
import { useLegajoAlumno } from '@/features/identity';
import { useAdminBillingOverview } from '@/hooks/useBilling';
import { useMyModules } from '@/hooks/useMyModules';
import { FEE_TYPE_LABELS, invoiceDisplayStatus } from '@/lib/billing';
import { formatMoney } from '@/lib/utils';

const FEE_TYPES = ['ADMINISTRATIVE_FEE', 'EXAM_FEE', 'RETAKEN_SUBJECT_FEE', 'DEGREE_ISSUANCE_FEE'];
const SUBJECT_FEE_TYPES = ['EXAM_FEE', 'RETAKEN_SUBJECT_FEE'];
const DESCRIPTION_REQUIRED = 'Escribí una descripción: el alumno la ve en su cuenta.';
const DUE_DATE_REQUIRED = 'Indicá cuándo vence.';
const CREATE_FAILED_MESSAGE = 'No pudimos crear el cargo. Probá de nuevo: no se va a duplicar.';

function enrollmentKey(enrollment) {
  return `${enrollment.enrollmentType}-${enrollment.enrollmentId}`;
}

function enrollmentLabel(enrollment) {
  const kind = enrollment.enrollmentType === 'COURSE' ? 'Curso' : 'Carrera';
  return `${kind}: ${enrollment.productName ?? enrollment.enrollmentId}`;
}

function currencyOf(overview) {
  const invoice = overview.flatMap((enrollment) => enrollment.invoices ?? []).find((candidate) => candidate.outstandingAmount?.currency);
  return invoice?.outstandingAmount.currency ?? 'ARS';
}

function Field({ id, label, error, hint, children }) {
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      {children}
      {error ? <FieldError>{error}</FieldError> : hint && <p className="text-size-12 text-ink-faint">{hint}</p>}
    </div>
  );
}

function ChargeForm({ studentId, overview, onDone }) {
  const [selectedKey, setSelectedKey] = useState(enrollmentKey(overview[0]));
  const [feeType, setFeeType] = useState(FEE_TYPES[0]);
  const [subjectId, setSubjectId] = useState('');
  const [description, setDescription] = useState('');
  const [amount, setAmount] = useState('');
  const [dueDate, setDueDate] = useState('');
  const [errors, setErrors] = useState({});
  const [failure, setFailure] = useState('');
  const attempt = useRef({ signature: null, key: null });
  const create = useCreateAdHocCharge(studentId);

  const enrollment = overview.find((candidate) => enrollmentKey(candidate) === selectedKey) ?? overview[0];
  const hasOverdueDebt = overview
    .flatMap((candidate) => candidate.invoices ?? [])
    .some((invoice) => invoiceDisplayStatus(invoice) === 'OVERDUE');
  const asksSubject = SUBJECT_FEE_TYPES.includes(feeType);
  const { data: subjects = [] } = useOfferingSubjects(enrollment, { enabled: asksSubject });
  const currency = currencyOf(overview);
  const parsedAmount = parseAmountInput(amount);
  const preview = parsedAmount.error ? null : formatMoney({ amount: parsedAmount.value, currency });

  function chooseEnrollment(key) {
    setSelectedKey(key);
    setSubjectId('');
  }

  function submit(event) {
    event.preventDefault();
    const found = {};
    if (!description.trim()) found.description = DESCRIPTION_REQUIRED;
    if (parsedAmount.error) found.amount = AMOUNT_ERROR_MESSAGES[parsedAmount.error];
    if (!dueDate) found.dueDate = DUE_DATE_REQUIRED;
    setErrors(found);
    setFailure('');
    if (Object.keys(found).length > 0) return;

    const body = {
      feeType,
      amount: { amount: parsedAmount.value, currency },
      dueDate,
      description: description.trim(),
      ...(asksSubject && subjectId && { subjectId: Number(subjectId) }),
    };
    const signature = JSON.stringify([selectedKey, body]);
    if (attempt.current.signature !== signature) attempt.current = { signature, key: newIdempotencyKey() };

    create.mutate(
      { enrollment, body, idempotencyKey: attempt.current.key },
      {
        onSuccess: () => {
          toast.success(`Creamos el cargo «${body.description}» por ${preview}.`);
          onDone();
        },
        onError: (error) => setFailure(error?.status && error.status < 500 ? error.message : CREATE_FAILED_MESSAGE),
      },
    );
  }

  return (
    <Card className="w-full max-w-xl p-5">
      <form className="flex flex-col gap-4" onSubmit={submit} noValidate>
        {failure && <Notice tone="danger" role="alert">{failure}</Notice>}

        <Field id="charge-enrollment" label="Inscripción">
          <NativeSelect id="charge-enrollment" className="min-h-11 md:min-h-9" value={selectedKey} onChange={(event) => chooseEnrollment(event.target.value)}>
            {overview.map((candidate) => (
              <NativeSelectOption key={enrollmentKey(candidate)} value={enrollmentKey(candidate)}>{enrollmentLabel(candidate)}</NativeSelectOption>
            ))}
          </NativeSelect>
        </Field>

        <Field id="charge-type" label="Tipo" hint={hasOverdueDebt ? 'Con deuda vencida no se puede crear un derecho a examen.' : null}>
          <NativeSelect id="charge-type" className="min-h-11 md:min-h-9" value={feeType} onChange={(event) => setFeeType(event.target.value)}>
            {FEE_TYPES.map((type) => (
              <NativeSelectOption key={type} value={type} disabled={type === 'EXAM_FEE' && hasOverdueDebt}>
                {FEE_TYPE_LABELS[type]}
              </NativeSelectOption>
            ))}
          </NativeSelect>
        </Field>

        {asksSubject && (
          <Field id="charge-subject" label="Materia (opcional)">
            <NativeSelect id="charge-subject" className="min-h-11 md:min-h-9" value={subjectId} onChange={(event) => setSubjectId(event.target.value)}>
              <NativeSelectOption value="">Sin materia</NativeSelectOption>
              {subjects.map((subject) => (
                <NativeSelectOption key={subject.id} value={subject.id}>{subject.name}</NativeSelectOption>
              ))}
            </NativeSelect>
          </Field>
        )}

        <Field id="charge-description" label="Descripción" error={errors.description} hint="El alumno la ve en su cuenta.">
          <Input id="charge-description" maxLength={255} value={description} aria-invalid={!!errors.description} onChange={(event) => setDescription(event.target.value)} />
        </Field>

        <Field id="charge-amount" label="Importe" error={errors.amount}>
          <Input
            id="charge-amount"
            inputMode="decimal"
            placeholder="0,00"
            value={amount}
            aria-invalid={!!errors.amount}
            onChange={(event) => setAmount(event.target.value)}
            onBlur={() => { if (!parsedAmount.error) setAmount(formatAmountEsAr(parsedAmount.value)); }}
          />
        </Field>

        <Field id="charge-due-date" label="Vence" error={errors.dueDate}>
          <DatePicker id="charge-due-date" value={dueDate} onChange={setDueDate} aria-invalid={!!errors.dueDate} />
        </Field>

        <div className="flex flex-col-reverse gap-2 sm:flex-row sm:justify-end">
          <Button type="button" variant="outline" className="max-md:h-11" onClick={onDone} disabled={create.isPending}>Cancelar</Button>
          <Button type="submit" variant="primary" className="max-md:h-11" loading={create.isPending}>
            {preview ? `Crear cargo de ${preview}` : 'Crear cargo'}
          </Button>
        </div>
      </form>
    </Card>
  );
}

export function AdHocChargePage() {
  const { studentId: studentParam } = useParams();
  const studentId = Number(studentParam);
  const navigate = useNavigate();
  const basePath = useRoleBasePath();
  const { billingMode, isLoading: loadingModules } = useMyModules();
  const { data: student } = useLegajoAlumno(studentId);
  const overview = useAdminBillingOverview(studentId);
  const backToAccount = () => navigate(`${basePath}/facturacion?alumno=${studentId}`);

  function renderBody() {
    if (loadingModules || overview.isLoading) return <Skeleton className="h-64 w-full max-w-xl" />;
    if (billingMode !== 'FULL') {
      return <EmptyState title="No disponible" description="Los cargos sueltos se crean solo con la facturación completa." />;
    }
    if (overview.isError) return <LoadErrorState error={overview.error} onRetry={overview.refetch} resource="la cuenta del alumno" />;
    if (!overview.data?.length) return <EmptyState title="Sin inscripciones" description="Este alumno no tiene inscripciones a cursos ni carreras." />;
    return <ChargeForm studentId={studentId} overview={overview.data} onDone={backToAccount} />;
  }

  return (
    <PageContainer
      title="Nuevo cargo"
      description={student ? `${student.apellido}, ${student.nombre} · el cargo queda pendiente de pago.` : 'El cargo queda pendiente de pago.'}
      action={<Button type="button" variant="outline" className="max-md:h-11" onClick={backToAccount}>Volver a la cuenta</Button>}
    >
      {renderBody()}
    </PageContainer>
  );
}
