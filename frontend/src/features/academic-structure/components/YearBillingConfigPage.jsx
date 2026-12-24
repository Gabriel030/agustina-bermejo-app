import { useMemo, useState } from 'react';
import { AlarmClock, BookOpen, CalendarDays, CalendarRange, ClipboardList, Clock, FileText, GraduationCap, Hash, Pause } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { toast } from '@/components/ui/toast-store';
import { ChangesBar } from '@/components/ChangesBar';
import { ChangesTable } from '@/components/ChangesTable';
import { Card } from '@/components/Card';
import { Stepper } from '@/components/Stepper';
import { InfoTip } from '@/components/charts/InfoTip';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect } from '@/components/ui/native-select';
import { Textarea } from '@/components/ui/textarea';
import { todayIsoDate } from '@/lib/billing';
import { useUpdateYearBillingConfiguration } from '@/features/academic-structure/hooks/useCohorts';
import { useAnnualUpfrontConfiguration, useSaveAnnualUpfrontChanges } from '@/features/academic-structure/hooks/useAnnualUpfrontConfiguration';
import { MESES } from '@/features/academic-structure/lib/aniosLectivos';
import {
  advanceOpeningError,
  billingTimeline,
  diffBillingForm,
  emissionMonthOf,
  formatIso,
  toBillingForm,
  toBillingPayload,
} from '@/features/academic-structure/lib/billingConfigForm';
import {
  ANNUAL_UPFRONT_REASON_MIN_LENGTH,
  annualChangeRowsOf,
  annualFieldErrors,
  annualReasonRequired,
  annualTimelineOf,
  toAnnualForm,
} from '@/features/academic-structure/lib/annualUpfrontConfiguration';
import { BillingSettingRow, BillingSettingSwitch, BillingSettingsSection } from './BillingSettingRow';
import { AnnualUpfrontSettingsSection } from './AnnualUpfrontSettingsSection';

const STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];

const SECOND_MONTH_BLOCK_REASON = 'Corregí los campos marcados para poder revisar';

function Timeline({ events, title }) {
  if (events.length === 0) return null;
  return (
    <Card className="flex flex-col gap-3 p-5">
      <h2 className="font-heading text-size-17 font-semibold text-ink">{title}</h2>
      <ol className="flex flex-col gap-2">
        {events.map((event) => (
          <li key={event.key} className="flex flex-wrap items-baseline gap-x-3 text-size-14">
            <span className="w-24 shrink-0 font-semibold tabular-nums text-ink">{formatIso(event.date)}</span>
            <span className="text-ink-soft">{event.label}</span>
          </li>
        ))}
      </ol>
    </Card>
  );
}

function leadMonthsTip(term, form) {
  if (!term?.enrollmentStart) return 'Cuántos meses antes de que abra la inscripción se emite la matrícula regular.';
  const emission = emissionMonthOf(term, form.enrollmentFeeLeadMonths);
  const opening = formatIso(term.enrollmentStart);
  const closing = formatIso(term.enrollmentEnd);
  return `Es cuántos meses antes de que abra la inscripción se emite la matrícula regular. Con ${form.enrollmentFeeLeadMonths} y la inscripción abriendo el ${opening}, la matrícula se genera en ${MESES[emission.month - 1].toLowerCase()} de ${emission.year}, entre el 1 y el 5. Vence al cierre de la ventana (${closing}), no a los 10 días.`;
}

function advanceTip(term) {
  const closing = term?.enrollmentEnd ? formatIso(term.enrollmentEnd) : 'el cierre de la ventana';
  const opening = term?.enrollmentStart ? formatIso(term.enrollmentStart) : 'el inicio de la ventana';
  return `Es la fecha desde la que se puede generar la matrícula del año siguiente para quien quiera adelantarla. «Con la inscripción» la abre el ${opening}. Una fecha anterior, por ejemplo 01/09, la adelanta. No puede pasar del ${closing}. Si queda después de la emisión regular, nadie va a poder adelantarla.`;
}

export function YearBillingConfigPage({ template, title, term, onClose }) {
  const update = useUpdateYearBillingConfiguration();
  const annual = useAnnualUpfrontConfiguration({ programId: template.programId, termId: template.termId, lectiveYear: term?.year });
  const saveAnnual = useSaveAnnualUpfrontChanges();
  const base = useMemo(() => toBillingForm(template), [template]);
  const [form, setForm] = useState(base);
  const [step, setStep] = useState('changes');
  const [opensFromDate, setOpensFromDate] = useState(base.advanceEnrollmentFeeOpensOn !== '');
  const [violations, setViolations] = useState([]);
  const [annualEdits, setAnnualEdits] = useState({});
  const [annualReason, setAnnualReason] = useState('');
  const twoFees = form.enrollmentFeeCount === '2';
  const rows = diffBillingForm(base, form);
  const annualBaseline = annual.baseline;
  const annualForm = annualBaseline ? { ...toAnnualForm(annualBaseline), ...annualEdits } : null;
  const annualRows = annualBaseline ? annualChangeRowsOf(annualBaseline, annualForm) : [];
  const annualErrors = annualForm ? annualFieldErrors(annualForm) : {};
  const annualHasErrors = Object.keys(annualErrors).length > 0;
  const annualNeedsReason = annualBaseline ? annualReasonRequired(annualBaseline, annualForm) : false;
  const annualReasonMissing = annualNeedsReason && annualReason.trim().length < ANNUAL_UPFRONT_REASON_MIN_LENGTH;
  const annualTimeline = annualBaseline ? annualTimelineOf({ baseline: annualBaseline, form: annualForm, today: todayIsoDate() }) : [];
  const changeRows = [...rows, ...annualRows];
  const openingError = advanceOpeningError(term, form.advanceEnrollmentFeeOpensOn);
  const secondMonthError = twoFees && Number(form.secondEnrollmentFeeMonth) <= Number(form.firstEnrollmentFeeMonth);
  const timeline = billingTimeline({ term, form });
  const blockedReason = openingError || secondMonthError || annualHasErrors ? SECOND_MONTH_BLOCK_REASON : undefined;

  function set(key, value) {
    setForm((current) => ({ ...current, [key]: value }));
  }

  function setAnnualField(key, value) {
    setAnnualEdits((current) => ({ ...current, [key]: value }));
  }

  function discard() {
    setForm(base);
    setOpensFromDate(base.advanceEnrollmentFeeOpensOn !== '');
    setViolations([]);
    setAnnualEdits({});
    setAnnualReason('');
  }

  function review() {
    if (openingError || annualHasErrors) return;
    if (secondMonthError) {
      toast.error('El mes de la segunda matrícula tiene que ser posterior al de la primera.');
      return;
    }
    setStep('confirm');
  }

  async function save() {
    setViolations([]);
    try {
      if (rows.length > 0) await update.mutateAsync({ templateId: template.id, ...toBillingPayload(form) });
      if (annualRows.length > 0) {
        await saveAnnual.mutateAsync({
          programId: template.programId,
          termId: template.termId,
          baseline: annualBaseline,
          form: annualForm,
          reason: annualReason.trim(),
          today: todayIsoDate(),
        });
      }
      toast.success('Configuración del año lectivo guardada.');
      onClose();
    } catch (error) {
      setViolations(error?.violations ?? []);
      toast.error(describeError(error, { fallback: 'No se pudo guardar la configuración.' }).message);
    }
  }

  const stepper = (
    <Stepper
      pasos={STEPS}
      pasoActual={step}
      pasosVisitados={step === 'confirm' ? ['changes', 'confirm'] : ['changes']}
      onStepClick={(key) => key === 'changes' && setStep('changes')}
      compact
    />
  );

  const violationList = violations.length > 0 && (
    <ul role="alert" className="list-disc space-y-1 pl-5 text-size-14 text-danger">
      {violations.map((violation) => (
        <li key={violation.code}>{violation.message}</li>
      ))}
    </ul>
  );

  if (step === 'confirm') {
    return (
      <div className="flex flex-col gap-5">
        <h2 className="font-heading text-size-20 font-semibold text-ink">Configurar cobro — {title}</h2>
        {stepper}
        <Card className="flex flex-col gap-4 p-5">
          <h3 className="font-heading text-size-17 font-semibold text-ink">Qué cambia</h3>
          {changeRows.length === 0 ? <p className="text-size-14 text-ink-soft">No hay cambios para confirmar.</p> : <ChangesTable rows={changeRows} />}
        </Card>
        {rows.length > 0 && <Timeline events={timeline} title="Qué va a pasar" />}
        {annualTimeline.length > 0 && <Timeline events={annualTimeline} title="Qué va a pasar con el pago anual" />}
        {rows.length > 0 && (
          <Card className="flex flex-col gap-2 p-5">
            <h3 className="font-heading text-size-17 font-semibold text-ink">Para tener en cuenta</h3>
            <ul className="flex list-disc flex-col gap-1 pl-5 text-size-14 text-ink-soft">
              <li>La matrícula anticipada se factura al precio de la versión cargada para el año siguiente y queda fija en la factura.</li>
              <li>No reserva vacante: pagarla no garantiza lugar.</li>
              <li>Si queda impaga al cierre de la ventana, se anula sola. Si está paga, no se devuelve.</li>
            </ul>
          </Card>
        )}
        {annualNeedsReason && (
          <Card className="flex flex-col gap-2 p-5">
            <Label htmlFor="anio-pago-anual-motivo">Motivo del cierre de la definición actual</Label>
            <Textarea id="anio-pago-anual-motivo" value={annualReason} onChange={(event) => setAnnualReason(event.target.value)} />
            <p className="text-size-12 text-ink-faint">Lo pide el cierre de la definición y queda registrado. Mínimo {ANNUAL_UPFRONT_REASON_MIN_LENGTH} caracteres.</p>
          </Card>
        )}
        {violationList}
        <div className="flex flex-wrap justify-end gap-2">
          <Button variant="outline" onClick={() => setStep('changes')} disabled={update.isPending || saveAnnual.isPending}>
            Volver a los cambios
          </Button>
          <Button
            variant="primary"
            onClick={save}
            disabled={changeRows.length === 0 || annualReasonMissing}
            loading={update.isPending || saveAnnual.isPending}
          >
            Guardar cambios
          </Button>
        </div>
      </div>
    );
  }

  return (
    <div className="flex flex-col gap-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h2 className="font-heading text-size-20 font-semibold text-ink">Configurar cobro — {title}</h2>
        <Button variant="outline" onClick={onClose}>
          Cancelar
        </Button>
      </div>
      {stepper}
      <div className="grid gap-5 lg:grid-cols-[minmax(0,1.3fr)_minmax(0,1fr)]">
        <div className="flex flex-col gap-5">
          <BillingSettingsSection title="Matrícula">
            <BillingSettingRow
              icon={CalendarDays}
              title="Matrícula anticipada · Abre"
              description="Desde cuándo se puede generar la del año siguiente."
              htmlFor="anio-apertura"
              tipLabel="Qué significa Matrícula anticipada · Abre"
              tip={advanceTip(term)}
            >
              <NativeSelect
                id="anio-apertura"
                className="sm:w-60"
                value={opensFromDate ? 'date' : 'window'}
                onChange={(event) => {
                  const fromDate = event.target.value === 'date';
                  setOpensFromDate(fromDate);
                  set('advanceEnrollmentFeeOpensOn', fromDate ? (term?.enrollmentStart?.split('T')[0] ?? '') : '');
                }}
              >
                <option value="window">Con la inscripción</option>
                <option value="date">Desde una fecha</option>
              </NativeSelect>
              {opensFromDate && (
                <Input
                  aria-label="Fecha de apertura de la matrícula anticipada"
                  type="date"
                  className="sm:w-60"
                  max={term?.enrollmentEnd?.split('T')[0]}
                  value={form.advanceEnrollmentFeeOpensOn}
                  onChange={(event) => set('advanceEnrollmentFeeOpensOn', event.target.value)}
                />
              )}
              {openingError && <p role="alert" className="text-size-12 text-danger">{openingError}</p>}
            </BillingSettingRow>

            <BillingSettingRow
              icon={Hash}
              title="Cantidad de matrículas por año"
              description="Cuántas matrículas se cobran en el año."
              htmlFor="anio-cantidad"
            >
              <NativeSelect id="anio-cantidad" className="sm:w-60" value={form.enrollmentFeeCount} onChange={(event) => set('enrollmentFeeCount', event.target.value)}>
                <option value="1">1 por año (cubre los dos cuatrimestres)</option>
                <option value="2">2 por año (una por cuatrimestre)</option>
              </NativeSelect>
            </BillingSettingRow>

            <BillingSettingRow
              icon={CalendarRange}
              title={`Mes de la ${twoFees ? 'primera ' : ''}matrícula`}
              description="Mes al que corresponde la matrícula."
              htmlFor="anio-primer-mes"
              tipLabel="Qué significa Mes de la matrícula"
              tip="Es el mes al que corresponde la matrícula. La emisión se calcula a partir de la apertura de la inscripción y de los meses de anticipación."
            >
              <NativeSelect id="anio-primer-mes" className="sm:w-60" value={form.firstEnrollmentFeeMonth} onChange={(event) => set('firstEnrollmentFeeMonth', event.target.value)}>
                {MESES.map((name, i) => <option key={name} value={String(i + 1)}>{name}</option>)}
              </NativeSelect>
            </BillingSettingRow>

            {twoFees && (
              <BillingSettingRow
                icon={CalendarRange}
                title="Mes de la segunda matrícula"
                description="Tiene que ser posterior al de la primera."
                htmlFor="anio-segundo-mes"
              >
                <NativeSelect id="anio-segundo-mes" className="sm:w-60" value={form.secondEnrollmentFeeMonth} onChange={(event) => set('secondEnrollmentFeeMonth', event.target.value)}>
                  {MESES.map((name, i) => <option key={name} value={String(i + 1)}>{name}</option>)}
                </NativeSelect>
              </BillingSettingRow>
            )}

            <BillingSettingRow
              icon={Clock}
              title="Meses de anticipación a la inscripción"
              description="Cuánto antes de abrir la inscripción se emite."
              htmlFor="anio-anticipacion"
              tipLabel="Qué significa Meses de anticipación"
              tip={leadMonthsTip(term, form)}
            >
              <div className="flex items-center gap-2">
                <Input id="anio-anticipacion" type="number" min="0" max="6" className="w-24" value={form.enrollmentFeeLeadMonths} onChange={(event) => set('enrollmentFeeLeadMonths', event.target.value)} />
                <span className="text-size-13 text-ink-soft">meses</span>
              </div>
            </BillingSettingRow>

            <BillingSettingRow
              icon={AlarmClock}
              title="Vencimiento si se emite fuera de ventana"
              description="Días para pagar una matrícula emitida tarde."
              htmlFor="anio-dias-tardia"
              tipLabel="Qué significa Días de vencimiento fuera de ventana"
              tip="Solo aplica si la matrícula se genera cuando la ventana de inscripción ya cerró: vence esa cantidad de días después de generarse. Con 10, una matrícula generada el 20/03 vence el 30/03."
            >
              <div className="flex items-center gap-2">
                <Input id="anio-dias-tardia" type="number" min="1" max="60" className="w-24" value={form.lateEnrollmentFeeDueDays} onChange={(event) => set('lateEnrollmentFeeDueDays', event.target.value)} />
                <span className="text-size-13 text-ink-soft">días</span>
              </div>
            </BillingSettingRow>
          </BillingSettingsSection>

          <BillingSettingsSection title="Quién paga">
            <BillingSettingRow
              icon={GraduationCap}
              title="Alumnos que solo rinden finales"
              description="¿Deben pagar la matrícula?"
              htmlFor="anio-solo-finales"
            >
              <BillingSettingSwitch id="anio-solo-finales" checked={form.requireEnrollmentFeeForFinalExamOnlyStudents} onCheckedChange={(checked) => set('requireEnrollmentFeeForFinalExamOnlyStudents', checked)} />
            </BillingSettingRow>

            <BillingSettingRow
              icon={Pause}
              title="Alumnos en pausa académica"
              description="¿Siguen pagando cuotas y matrícula?"
              htmlFor="anio-paga-pausa"
            >
              <BillingSettingSwitch id="anio-paga-pausa" checked={form.paysWhilePaused} onCheckedChange={(checked) => set('paysWhilePaused', checked)} />
            </BillingSettingRow>
          </BillingSettingsSection>

          <BillingSettingsSection
            title="Qué se bloquea con matrícula impaga"
            tipLabel="Qué significa Qué bloquea la matrícula impaga"
            tip="Si la matrícula está impaga, la alumna no puede hacer lo que esté activado acá hasta que la pague."
          >
            <BillingSettingRow icon={BookOpen} title="Inscripción a materias" description="Hasta que pague la matrícula." htmlFor="anio-bloquea-materias">
              <BillingSettingSwitch id="anio-bloquea-materias" checked={form.blocksEnrollment} onCheckedChange={(checked) => set('blocksEnrollment', checked)} />
            </BillingSettingRow>

            <BillingSettingRow icon={ClipboardList} title="Inscripción a mesas de examen" description="Hasta que pague la matrícula." htmlFor="anio-bloquea-mesas">
              <BillingSettingSwitch id="anio-bloquea-mesas" checked={form.blocksExamRegistration} onCheckedChange={(checked) => set('blocksExamRegistration', checked)} />
            </BillingSettingRow>

            <BillingSettingRow icon={FileText} title="Pedido de certificados" description="Hasta que pague la matrícula." htmlFor="anio-bloquea-certificados">
              <BillingSettingSwitch id="anio-bloquea-certificados" checked={form.blocksCertificates} onCheckedChange={(checked) => set('blocksCertificates', checked)} />
            </BillingSettingRow>
          </BillingSettingsSection>

          <AnnualUpfrontSettingsSection
            lectiveYear={term?.year}
            baseline={annualBaseline}
            form={annualForm}
            listPrice={annual.listPrice}
            terms={annual.terms}
            errors={annualErrors}
            isLoading={annual.isLoading}
            isError={annual.isError}
            error={annual.error}
            onRetry={annual.refetch}
            onChange={setAnnualField}
          />
        </div>

        <Timeline events={timeline} title={`Así queda el año ${title.replace('Año lectivo ', '')}`} />
      </div>
      <ChangesBar
        changeCount={changeRows.length}
        blockedReason={blockedReason}
        info="Primero revisás qué cambia y después confirmás con Guardar cambios."
        onDiscard={discard}
        onReview={review}
      />
    </div>
  );
}
