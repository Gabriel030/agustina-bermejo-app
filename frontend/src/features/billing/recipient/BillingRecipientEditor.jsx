import { TriangleAlert } from 'lucide-react';
import { FormField, SelectField } from '@/features/academic-structure';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { Notice } from '@/components/Notice';
import { cn } from '@/lib/utils';
import {
  BILLING_DOCUMENT_OPTIONS,
  DOCUMENT_NUMBER_MAX,
  EMAIL_MAX,
  FISCAL_ADDRESS_MAX,
  LEGAL_NAME_MAX,
  VAT_CONDITION_OPTIONS,
} from './billingRecipient';

function ModeOption({ value, checked, id, title, description, compact }) {
  return (
    <Label
      htmlFor={id}
      className={cn(
        'items-start gap-3 rounded-control border border-border bg-surface leading-snug has-[:focus-visible]:outline-2 has-[:focus-visible]:outline-offset-2 has-[:focus-visible]:outline-(--focus-ring)',
        compact ? 'p-2.5' : 'p-3.5',
        checked && 'border-primary bg-accent-soft',
      )}
    >
      <RadioGroupItem value={value} id={id} className="mt-0.5" />
      <span className="flex flex-col gap-0.5">
        <b className="text-size-14 text-ink">{title}</b>
        {description && <span className="font-normal text-ink-soft">{description}</span>}
      </span>
    </Label>
  );
}

export function BillingRecipientEditor({
  draft,
  errors,
  showRequiredErrors,
  onChange,
  idPrefix,
  groupLabel,
  selfOption,
  thirdPartyOption,
  authorizationNotice = false,
  compact = false,
}) {
  const isThirdParty = draft.mode === 'THIRD_PARTY';
  const errorOf = (field) => {
    const error = errors[field];
    if (!error) return undefined;
    return showRequiredErrors || error.kind === 'invalid' ? error.message : undefined;
  };
  const idOf = (field) => `${idPrefix}-${field}`;
  const describedBy = (field) => (errorOf(field) ? `${idOf(field)}-error` : undefined);

  return (
    <div className="flex flex-col gap-4">
      <RadioGroup value={draft.mode} onValueChange={(mode) => onChange({ mode })} aria-label={groupLabel} className="gap-2.5">
        <ModeOption value="SELF" id={idOf('mode-self')} checked={!isThirdParty} compact={compact} {...selfOption} />
        <ModeOption value="THIRD_PARTY" id={idOf('mode-third-party')} checked={isThirdParty} compact={compact} {...thirdPartyOption} />
      </RadioGroup>

      {isThirdParty && authorizationNotice && (
        <Notice tone="warning" icon={TriangleAlert} title="Cargá solo datos de quien te autorizó">
          Para facturar a nombre de otra persona o de una empresa tenés que tener su autorización. Usamos estos datos únicamente para emitir tus comprobantes.
        </Notice>
      )}

      {isThirdParty && (
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="sm:col-span-2">
            <FormField id={idOf('legalName')} label="Razón social o nombre completo" plainLabel error={errorOf('legalName')}>
              <Input
                id={idOf('legalName')}
                value={draft.legalName}
                maxLength={LEGAL_NAME_MAX}
                placeholder="Ej.: Fernández Ingeniería SRL"
                aria-invalid={!!errorOf('legalName')}
                aria-describedby={describedBy('legalName')}
                onChange={(event) => onChange({ legalName: event.target.value })}
              />
            </FormField>
          </div>
          <SelectField
            id={idOf('documentType')}
            label="Tipo de documento"
            plainLabel
            value={draft.documentType}
            options={BILLING_DOCUMENT_OPTIONS}
            onChange={(documentType) => onChange({ documentType })}
          />
          <FormField
            id={idOf('documentNumber')}
            label="Número"
            plainLabel
            error={errorOf('documentNumber')}
            hint={draft.documentType === 'DNI' ? '7 u 8 números, sin puntos.' : '11 dígitos; podés escribirlos con o sin guiones.'}
          >
            <Input
              id={idOf('documentNumber')}
              value={draft.documentNumber}
              maxLength={DOCUMENT_NUMBER_MAX}
              inputMode="numeric"
              aria-invalid={!!errorOf('documentNumber')}
              aria-describedby={describedBy('documentNumber')}
              onChange={(event) => onChange({ documentNumber: event.target.value })}
            />
          </FormField>
          <div className="sm:col-span-2 sm:max-w-[calc(50%-0.5rem)]">
            <SelectField
              id={idOf('vatCondition')}
              label="Condición frente al IVA"
              plainLabel
              value={draft.vatCondition}
              options={VAT_CONDITION_OPTIONS}
              error={errorOf('vatCondition')}
              onChange={(vatCondition) => onChange({ vatCondition })}
            />
          </div>
          <div className="sm:col-span-2">
            <FormField id={idOf('fiscalAddress')} label="Domicilio fiscal" plainLabel error={errorOf('fiscalAddress')}>
              <Input
                id={idOf('fiscalAddress')}
                value={draft.fiscalAddress}
                maxLength={FISCAL_ADDRESS_MAX}
                aria-invalid={!!errorOf('fiscalAddress')}
                aria-describedby={describedBy('fiscalAddress')}
                onChange={(event) => onChange({ fiscalAddress: event.target.value })}
              />
            </FormField>
          </div>
          <div className="sm:col-span-2">
            <FormField
              id={idOf('email')}
              label="Correo para enviar el comprobante"
              plainLabel
              optional
              error={errorOf('email')}
              hint="Los avisos de deuda siguen llegando solo al alumno."
            >
              <Input
                id={idOf('email')}
                type="email"
                value={draft.email}
                maxLength={EMAIL_MAX}
                aria-invalid={!!errorOf('email')}
                aria-describedby={describedBy('email')}
                onChange={(event) => onChange({ email: event.target.value })}
              />
            </FormField>
          </div>
        </div>
      )}
    </div>
  );
}
