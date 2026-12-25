import { Link } from 'react-router-dom';
import { Lock, TriangleAlert } from 'lucide-react';
import { Card } from '@/components/Card';
import { DatePicker } from '@/components/DatePicker';
import { DescriptionList } from '@/components/DescriptionList';
import { FieldError } from '@/components/FieldError';
import { InfoTip } from '@/components/InfoTip';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { useReviewBasePath } from '@/features/enrollment/hooks/useReviewBasePath';
import { useCampaignCreation } from '@/features/crm/hooks/useCampaignCreation';
import {
  CAMPAIGN_CHANNEL_DESCRIPTION,
  CAMPAIGN_CHANNEL_LABEL,
  CAMPAIGN_CHANNELS,
  CAMPAIGN_KIND_LABEL,
  appliesToText,
  definitionOptionLabel,
  definitionWindowText,
  discountValueText,
} from '@/features/crm/lib/campaign';
import { CAMPAIGN_NAME_MAX_LENGTH, CAMPAIGN_SCOPES } from '@/features/crm/lib/campaignForm';

const SUMMARY_INFO = 'Es inscriptos sobre alcanzados. Cuenta a los interesados de la campaña cuya inscripción se aprueba durante la vigencia.';
const DEFINITION_INFO = 'Facturación define el catálogo de descuentos y lo aplica al inscribirse, según su propia regla. Acá solo elegís cuál difundir: el CRM no lo calcula ni lo otorga.';

function RequiredMark() {
  return <span className="text-danger" aria-hidden="true"> *</span>;
}

function FieldBlock({ id, label, required = false, help, error, children }) {
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id}>
        {label}
        {required && <RequiredMark />}
      </Label>
      {children}
      {help && !error && <span className="text-size-12 text-ink-soft">{help}</span>}
      {error && <FieldError id={`${id}-error`}>{error}</FieldError>}
    </div>
  );
}

function FormSection({ title, info, help, children }) {
  return (
    <Card className="flex flex-col gap-4 p-5">
      <div className="flex items-center gap-2">
        <h2 className="text-size-16 font-semibold text-ink">{title}</h2>
        {info}
      </div>
      {help && <p className="text-size-13 text-ink-soft">{help}</p>}
      {children}
    </Card>
  );
}

function DefinitionConditions({ definition, programNames, cohortLabel, basePath }) {
  return (
    <div className="flex flex-col gap-3 rounded-card bg-neutral-bg p-4">
      <p className="flex items-center gap-2 text-size-13 font-semibold text-ink">
        <Lock aria-hidden="true" className="size-4" />
        Condiciones definidas en Facturación · solo lectura
      </p>
      <DescriptionList
        labelWidth="10rem"
        items={[
          { label: 'Tipo', value: CAMPAIGN_KIND_LABEL[definition.discountType] },
          { label: 'Descuento', value: <span className="font-heading font-bold tabular-nums">{discountValueText(definition.calculation)}</span> },
          { label: 'Se aplica sobre', value: appliesToText(definition) },
          { label: 'Ventana de la definición', value: definitionWindowText(definition) },
          { label: 'Carreras', value: definition.programId == null ? 'Todas' : programNames.get(definition.programId) ?? '—' },
          { label: 'Cohortes', value: definition.programCohortId == null ? 'Todas' : cohortLabel ?? '—' },
        ]}
      />
      <Link to={`${basePath}/descuentos`} className="inline-flex w-fit items-center gap-1.5 text-size-13 font-semibold text-accent underline">
        Ver la regla en Facturación
      </Link>
    </div>
  );
}

export function CampaignCreate() {
  const creation = useCampaignCreation();
  const basePath = useReviewBasePath();
  const { draft, errors, selectedDefinition, serverNotice } = creation;
  const windowFrom = selectedDefinition?.enrollmentWindowFrom ?? undefined;
  const windowTo = selectedDefinition?.enrollmentWindowTo ?? undefined;
  const programNames = new Map(creation.programs.map((program) => [program.id, program.name]));
  const cohortLabel = creation.cohorts.find((cohort) => cohort.id === selectedDefinition?.programCohortId)?.label;
  const isCohortScope = draft.scope === CAMPAIGN_SCOPES.COHORT;

  return (
    <PageContainer
      title="Nueva campaña"
      description="Elegí una definición de Facturación y a quiénes se la mostrás."
      breadcrumb={[{ label: 'CRM', to: `${basePath}/crm/resumen` }, { label: 'Campañas', to: `${basePath}/crm/campanias` }, { label: 'Nueva campaña' }]}
    >
      {serverNotice && (
        <Notice tone="danger" role="alert" title={serverNotice.title} icon={TriangleAlert} className="mb-4">
          {serverNotice.message}
        </Notice>
      )}
      <div className="grid gap-4 lg:grid-cols-[minmax(0,1fr)_minmax(260px,320px)]">
        <div className="flex flex-col gap-4">
          <FormSection title="Datos de la campaña">
            <FieldBlock
              id="campaign-name"
              label="Nombre"
              required
              help="Lo ven solo los equipos internos. Los interesados ven el nombre de la promoción."
              error={errors.name}
            >
              <Input
                id="campaign-name"
                maxLength={CAMPAIGN_NAME_MAX_LENGTH}
                placeholder="Ej.: Promo Enfermería Marzo 2027"
                value={draft.name}
                aria-invalid={Boolean(errors.name)}
                onChange={(event) => creation.updateDraft({ name: event.target.value })}
              />
            </FieldBlock>
          </FormSection>

          <FormSection
            title="Definición de Facturación"
            info={<InfoTip label="Quién define el descuento">{DEFINITION_INFO}</InfoTip>}
          >
            <FieldBlock id="campaign-definition" label="Definición" required error={errors.discountDefinitionId}>
              <NativeSelect
                id="campaign-definition"
                value={draft.discountDefinitionId}
                aria-invalid={Boolean(errors.discountDefinitionId)}
                onChange={(event) => creation.updateDraft({ discountDefinitionId: event.target.value })}
              >
                <NativeSelectOption value="">Elegí una definición</NativeSelectOption>
                {creation.campaignDefinitions.map((definition) => (
                  <NativeSelectOption key={definition.id} value={String(definition.id)}>
                    {definitionOptionLabel(definition)}
                  </NativeSelectOption>
                ))}
              </NativeSelect>
            </FieldBlock>
            {selectedDefinition && (
              <DefinitionConditions
                definition={selectedDefinition}
                programNames={programNames}
                cohortLabel={cohortLabel}
                basePath={basePath}
              />
            )}
          </FormSection>

          <FormSection title="Alcance">
            <RadioGroup
              aria-label="Alcance"
              value={draft.scope}
              onValueChange={creation.changeScope}
              className="grid gap-2 md:grid-cols-2"
            >
              <Label className="flex items-start gap-2.5 rounded-card border border-border p-3 text-ink">
                <RadioGroupItem value={CAMPAIGN_SCOPES.CAREER} className="mt-0.5" />
                <span className="flex flex-col">
                  <span className="text-size-14 font-semibold">Toda la carrera</span>
                  <span className="text-size-12 text-ink-soft">Interesados de cualquier cohorte de la carrera.</span>
                </span>
              </Label>
              <Label className="flex items-start gap-2.5 rounded-card border border-border p-3 text-ink">
                <RadioGroupItem value={CAMPAIGN_SCOPES.COHORT} className="mt-0.5" />
                <span className="flex flex-col">
                  <span className="text-size-14 font-semibold">Una cohorte</span>
                  <span className="text-size-12 text-ink-soft">Solo interesados de una cohorte puntual.</span>
                </span>
              </Label>
            </RadioGroup>
            <div className="grid gap-4 md:grid-cols-2">
              <FieldBlock id="campaign-program" label="Carrera" required error={errors.programId}>
                <NativeSelect
                  id="campaign-program"
                  value={draft.programId}
                  aria-invalid={Boolean(errors.programId)}
                  onChange={(event) => creation.changeProgram(event.target.value)}
                >
                  <NativeSelectOption value="">Elegí una carrera</NativeSelectOption>
                  {creation.programs.map((program) => (
                    <NativeSelectOption key={program.id} value={String(program.id)}>
                      {program.name}
                    </NativeSelectOption>
                  ))}
                </NativeSelect>
              </FieldBlock>
              {isCohortScope && (
                <FieldBlock id="campaign-cohort" label="Cohorte" required error={errors.programCohortId}>
                  <NativeSelect
                    id="campaign-cohort"
                    value={draft.programCohortId}
                    disabled={!draft.programId}
                    aria-invalid={Boolean(errors.programCohortId)}
                    onChange={(event) => creation.updateDraft({ programCohortId: event.target.value })}
                  >
                    <NativeSelectOption value="">Elegí una cohorte</NativeSelectOption>
                    {creation.cohorts.map((cohort) => (
                      <NativeSelectOption key={cohort.id} value={String(cohort.id)}>
                        {cohort.label}
                      </NativeSelectOption>
                    ))}
                  </NativeSelect>
                </FieldBlock>
              )}
            </div>
          </FormSection>

          <FormSection
            title="Vigencia de la campaña"
            help={
              selectedDefinition
                ? `Tiene que estar dentro de la ventana de la definición: ${definitionWindowText(selectedDefinition).toLowerCase()}.`
                : 'Elegí una definición para ver su ventana de vigencia.'
            }
          >
            <div className="grid gap-4 md:grid-cols-2">
              <FieldBlock id="campaign-from" label="Desde" required error={errors.validFrom}>
                <DatePicker
                  id="campaign-from"
                  value={draft.validFrom}
                  min={windowFrom}
                  max={windowTo}
                  aria-label="Fecha de inicio"
                  aria-invalid={Boolean(errors.validFrom)}
                  onChange={(validFrom) => creation.updateDraft({ validFrom })}
                />
              </FieldBlock>
              <FieldBlock id="campaign-to" label="Hasta" required error={errors.validTo}>
                <DatePicker
                  id="campaign-to"
                  value={draft.validTo}
                  min={windowFrom}
                  max={windowTo}
                  aria-label="Fecha de fin"
                  aria-invalid={Boolean(errors.validTo)}
                  onChange={(validTo) => creation.updateDraft({ validTo })}
                />
              </FieldBlock>
            </div>
          </FormSection>

          <FormSection title="Canales de difusión" help="Dónde ven la campaña los interesados del alcance.">
            <fieldset className="flex flex-col gap-3">
              <legend className="sr-only">Canales de difusión</legend>
              {CAMPAIGN_CHANNELS.map((channel) => (
                <Label key={channel} className="flex items-start gap-2.5 text-ink">
                  <Checkbox
                    className="mt-0.5"
                    checked={draft.channels.includes(channel)}
                    onCheckedChange={(checked) => creation.toggleChannel(channel, checked === true)}
                  />
                  <span className="flex flex-col">
                    <span className="text-size-14 font-semibold">{CAMPAIGN_CHANNEL_LABEL[channel]}</span>
                    <span className="text-size-12 text-ink-soft">{CAMPAIGN_CHANNEL_DESCRIPTION[channel]}</span>
                  </span>
                </Label>
              ))}
            </fieldset>
            {errors.channels && <FieldError id="campaign-channels-error">{errors.channels}</FieldError>}
          </FormSection>
        </div>

        <Card className="flex h-fit flex-col gap-3 p-5" aria-label="Resumen">
          <div className="flex items-center gap-2">
            <h2 className="text-size-16 font-semibold text-ink">Resumen</h2>
            <InfoTip label="Cómo se mide la conversión">{SUMMARY_INFO}</InfoTip>
          </div>
          <DescriptionList
            labelWidth="8rem"
            items={[
              { label: 'Definición', value: selectedDefinition?.name ?? '—' },
              {
                label: 'Descuento',
                value: selectedDefinition
                  ? `${discountValueText(selectedDefinition.calculation)} · ${appliesToText(selectedDefinition)}`
                  : '—',
              },
              { label: 'Canales', value: draft.channels.map((channel) => CAMPAIGN_CHANNEL_LABEL[channel]).join(', ') || '—' },
            ]}
          />
        </Card>
      </div>

      <div className="mt-4 flex flex-wrap items-center justify-end gap-2">
        <Button type="button" variant="outline" onClick={creation.cancel}>
          Cancelar
        </Button>
        <Button type="button" variant="outline" disabled={creation.pending} onClick={creation.saveDraft}>
          Guardar borrador
        </Button>
        <Button type="button" variant="primary" loading={creation.pending} onClick={creation.saveAndActivate}>
          Guardar y activar
        </Button>
      </div>
    </PageContainer>
  );
}
