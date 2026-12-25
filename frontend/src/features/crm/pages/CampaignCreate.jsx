import { Card } from '@/components/Card';
import { DatePicker } from '@/components/DatePicker';
import { DescriptionList } from '@/components/DescriptionList';
import { FieldError } from '@/components/FieldError';
import { PageContainer } from '@/components/PageContainer';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { useCampaignCreation } from '@/features/crm/hooks/useCampaignCreation';
import {
  CAMPAIGN_CHANNEL_LABEL,
  CAMPAIGN_CHANNELS,
  CAMPAIGN_KIND_LABEL,
  appliesToText,
  definitionOptionLabel,
  definitionWindowText,
  discountValueText,
} from '@/features/crm/lib/campaign';
import { CAMPAIGN_NAME_MAX_LENGTH, CAMPAIGN_SCOPES } from '@/features/crm/lib/campaignForm';

function FieldBlock({ id, label, error, children }) {
  return (
    <div className="flex flex-col gap-1.5">
      <Label htmlFor={id}>{label}</Label>
      {children}
      {error && <FieldError id={`${id}-error`}>{error}</FieldError>}
    </div>
  );
}

function DefinitionSummary({ definition }) {
  if (!definition) {
    return <p className="text-size-14 text-ink-soft">Elegí una definición para ver sus condiciones.</p>;
  }
  return (
    <DescriptionList
      labelWidth="9rem"
      items={[
        { label: 'Tipo', value: CAMPAIGN_KIND_LABEL[definition.discountType] },
        { label: 'Descuento', value: <span className="font-heading font-bold tabular-nums">{discountValueText(definition.calculation)}</span> },
        { label: 'Se aplica sobre', value: appliesToText(definition) },
        { label: 'Ventana', value: definitionWindowText(definition) },
      ]}
    />
  );
}

export function CampaignCreate() {
  const creation = useCampaignCreation();
  const { draft, errors, selectedDefinition } = creation;
  const windowFrom = selectedDefinition?.enrollmentWindowFrom ?? undefined;
  const windowTo = selectedDefinition?.enrollmentWindowTo ?? undefined;

  return (
    <PageContainer
      title="Nueva campaña"
      description="Elegí una promoción de Facturación y a quiénes se la mostrás."
    >
      <div className="grid gap-4 lg:grid-cols-[minmax(0,1fr)_minmax(260px,320px)]">
        <div className="flex flex-col gap-4">
          <Card className="flex flex-col gap-4 p-5">
            <h2 className="text-size-16 font-semibold text-ink">Datos de la campaña</h2>
            <FieldBlock id="campaign-name" label="Nombre" error={errors.name}>
              <Input
                id="campaign-name"
                maxLength={CAMPAIGN_NAME_MAX_LENGTH}
                value={draft.name}
                aria-invalid={Boolean(errors.name)}
                onChange={(event) => creation.updateDraft({ name: event.target.value })}
              />
            </FieldBlock>
          </Card>

          <Card className="flex flex-col gap-4 p-5">
            <h2 className="text-size-16 font-semibold text-ink">Definición de Facturación</h2>
            <FieldBlock id="campaign-definition" label="Definición" error={errors.discountDefinitionId}>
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
            <DefinitionSummary definition={selectedDefinition} />
          </Card>

          <Card className="flex flex-col gap-4 p-5">
            <h2 className="text-size-16 font-semibold text-ink">Alcance</h2>
            <RadioGroup
              aria-label="Alcance"
              value={draft.scope}
              onValueChange={creation.changeScope}
              className="grid gap-2 md:grid-cols-2"
            >
              <Label className="flex items-center gap-2.5 text-size-14 text-ink">
                <RadioGroupItem value={CAMPAIGN_SCOPES.CAREER} />
                Toda la carrera
              </Label>
              <Label className="flex items-center gap-2.5 text-size-14 text-ink">
                <RadioGroupItem value={CAMPAIGN_SCOPES.COHORT} />
                Una cohorte
              </Label>
            </RadioGroup>
            <div className="grid gap-4 md:grid-cols-2">
              <FieldBlock id="campaign-program" label="Carrera" error={errors.programId}>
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
              {creation.draft.scope === CAMPAIGN_SCOPES.COHORT && (
                <FieldBlock id="campaign-cohort" label="Cohorte" error={errors.programCohortId}>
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
          </Card>

          <Card className="flex flex-col gap-4 p-5">
            <h2 className="text-size-16 font-semibold text-ink">Vigencia de la campaña</h2>
            <div className="grid gap-4 md:grid-cols-2">
              <FieldBlock id="campaign-from" label="Desde" error={errors.validFrom}>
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
              <FieldBlock id="campaign-to" label="Hasta" error={errors.validTo}>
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
          </Card>

          <Card className="flex flex-col gap-3 p-5">
            <h2 className="text-size-16 font-semibold text-ink">Canales de difusión</h2>
            <fieldset className="flex flex-col gap-3">
              <legend className="sr-only">Canales de difusión</legend>
              {CAMPAIGN_CHANNELS.map((channel) => (
                <Label key={channel} className="flex items-center gap-2.5 text-size-14 text-ink">
                  <Checkbox
                    checked={draft.channels.includes(channel)}
                    onCheckedChange={(checked) => creation.toggleChannel(channel, checked === true)}
                  />
                  {CAMPAIGN_CHANNEL_LABEL[channel]}
                </Label>
              ))}
            </fieldset>
            {errors.channels && <FieldError id="campaign-channels-error">{errors.channels}</FieldError>}
          </Card>
        </div>

        <Card className="flex h-fit flex-col gap-3 p-5">
          <h2 className="text-size-16 font-semibold text-ink">Resumen</h2>
          <DescriptionList
            labelWidth="8rem"
            items={[
              { label: 'Definición', value: selectedDefinition?.name ?? '—' },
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
