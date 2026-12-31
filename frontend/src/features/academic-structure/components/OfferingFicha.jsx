import { useId, useState } from 'react';
import { Link } from 'react-router-dom';
import { AlertCircle, Pencil } from 'lucide-react';
import { Card } from '@/components/Card';
import { ChangesTable } from '@/components/ChangesTable';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { FieldError } from '@/components/FieldError';
import { Notice } from '@/components/Notice';
import { StatusPill } from '@/components/StatusPill';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Stepper } from '@/components/Stepper';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { NativeSelect } from '@/components/ui/native-select';
import { Textarea } from '@/components/ui/textarea';
import { toast } from '@/components/ui/toast-store';
import { displayValue } from '@/features/academic-structure/lib/offeringDraft';
import { smoothScrollBehavior } from '@/lib/scrollBehavior';
import { cn } from '@/lib/utils';

const STEPS = [
  { key: 'changes', label: 'Cambios' },
  { key: 'confirm', label: 'Confirmar' },
];
const ACTION_BUTTON = 'min-h-11 md:min-h-8';

export function ReadField({ label, value, wide, hint }) {
  return (
    <div className={cn('flex min-w-0 flex-col gap-1', wide && 'md:col-span-3')}>
      <dt className="text-size-12 font-semibold text-ink-faint">{label}</dt>
      <dd className={cn('min-h-10 whitespace-pre-line break-words rounded-control bg-muted px-3 py-2 text-size-13-5', value ? 'text-ink' : 'italic text-ink-faint')}>
        {value || 'Sin cargar'}
      </dd>
      {hint && <dd className="text-size-12 text-ink-faint">{hint}</dd>}
    </div>
  );
}

function EditField({ field, value, error, changed, disabled, onChange }) {
  const id = useId();
  const props = {
    id,
    value,
    disabled,
    className: cn(changed && 'border-primary bg-accent-soft'),
    'aria-invalid': error ? 'true' : undefined,
    'aria-describedby': [field.hint && `${id}-hint`, error && `${id}-error`].filter(Boolean).join(' ') || undefined,
    onChange: (event) => onChange(field.key, event.target.value),
  };
  return (
    <div className={cn('flex min-w-0 flex-col gap-1', field.wide && 'md:col-span-3')}>
      <label htmlFor={id} className="text-size-12 font-semibold text-ink-faint">{field.label}</label>
      {field.options ? (
        <NativeSelect {...props}>
          {field.options.map((option) => (
            <option key={option.value} value={option.value}>{option.label}</option>
          ))}
        </NativeSelect>
      ) : field.type === 'area' ? (
        <Textarea {...props} rows={3} maxLength={field.maxLength} />
      ) : (
        <Input {...props} type={field.type ?? 'text'} maxLength={field.maxLength} />
      )}
      {field.hint && <span id={`${id}-hint`} className="text-size-12 text-ink-faint">{field.hint}</span>}
      {error && <FieldError id={`${id}-error`}>{error}</FieldError>}
    </div>
  );
}

export function FichaSections({ sections, base, draft, editing, errors, onChange, overrides = {} }) {
  return sections.map((section) => (
    <FichaCard key={section.title} title={section.title}>
      {editing ? (
        <>
          <div className="grid grid-cols-1 gap-3.5 md:grid-cols-3">
            {section.fields.filter((field) => field.visible?.(draft) ?? true).map((field) => (
              <EditField
                key={field.key}
                field={overrides[field.key]?.hint ? { ...field, hint: overrides[field.key].hint } : field}
                value={draft[field.key]}
                error={errors[field.key]}
                changed={draft[field.key] !== base[field.key]}
                disabled={overrides[field.key]?.disabled}
                onChange={onChange}
              />
            ))}
          </div>
          {section.fields.map((field) => overrides[field.key]?.after && <div key={field.key}>{overrides[field.key].after}</div>)}
        </>
      ) : (
        <dl className="grid grid-cols-1 gap-3.5 md:grid-cols-3">
          {section.fields.filter((field) => field.visible?.(base) ?? true).map((field) => (
            <ReadField key={field.key} label={field.label} value={overrides[field.key]?.readValue ?? displayValue(field, base[field.key])} wide={field.wide} hint={field.hint} />
          ))}
        </dl>
      )}
    </FichaCard>
  ));
}

export function FichaCard({ title, description, children }) {
  const headingId = useId();
  return (
    <Card role="region" aria-labelledby={headingId} className="flex flex-col gap-4 p-4 md:p-5">
      <div className="flex flex-col gap-1">
        <h2 id={headingId} className="font-heading text-size-15 font-semibold text-ink">{title}</h2>
        {description && <p className="text-size-12-5 text-ink-soft">{description}</p>}
      </div>
      {children}
    </Card>
  );
}

export function ElsewhereCard({ rows, editing }) {
  return (
    <FichaCard
      title="Se configura en otra pantalla"
      description={editing ? 'Acá solo se consulta; «Editar» no lo habilita.' : 'Acá solo se consulta.'}
    >
      <ul className="flex flex-col">
        {rows.map((row) => (
          <li key={row.label} className="flex flex-wrap items-center justify-between gap-x-4 gap-y-1 border-t border-border py-3 first:border-t-0 first:pt-0 last:pb-0">
            <b className="text-size-13 text-ink md:w-52">{row.label}</b>
            <span className="min-w-40 flex-1 text-size-13 text-ink-soft">{row.value}</span>
            {row.below ? (
              <Button
                variant="link"
                className="min-h-11 px-0 text-size-13 font-semibold md:min-h-0"
                onClick={() => document.getElementById('ciclos')?.scrollIntoView({ behavior: smoothScrollBehavior() })}
              >
                Ver abajo
              </Button>
            ) : row.to ? (
              <Link to={row.to} className="inline-flex min-h-11 items-center text-size-13 font-semibold text-primary md:min-h-0">
                {editing ? 'Abrir (sale de la edición)' : 'Abrir'}
                <span className="sr-only"> {row.label}</span>
              </Link>
            ) : (
              <span className="text-size-12 text-ink-faint">{row.note}</span>
            )}
          </li>
        ))}
      </ul>
    </FichaCard>
  );
}

export function FichaHeaderActions({ ficha, hasChanges }) {
  const [leaving, setLeaving] = useState(false);
  if (ficha.step) return null;
  if (!ficha.editing) {
    return (
      <Button variant="primary" className={ACTION_BUTTON} onClick={ficha.start}>
        <Pencil className="mr-1.5 h-4 w-4" />
        Editar
      </Button>
    );
  }
  return (
    <>
      <Button variant="outline" className={ACTION_BUTTON} onClick={() => (hasChanges ? setLeaving(true) : ficha.stop())}>
        Salir de la edición
      </Button>
      <ConfirmActionDialog
        open={leaving}
        onOpenChange={setLeaving}
        title="¿Descartar los cambios?"
        description="Tenés cambios sin aplicar."
        cancelLabel="Seguir editando"
        confirmLabel="Descartar y salir"
        onConfirm={() => {
          setLeaving(false);
          ficha.stop();
        }}
      />
    </>
  );
}

export function FichaChangesBar({ ficha, changeCount, errors }) {
  if (!ficha.editing) return null;
  const blocked = Object.keys(errors).length > 0;
  const idle = changeCount === 0;
  return (
    <StickyActionBar
      aria-label="Cambios por aplicar"
      summary={idle ? 'Sin cambios por aplicar' : `${changeCount} ${changeCount === 1 ? 'cambio' : 'cambios'} por aplicar`}
      hint={idle ? 'Cambiá un valor para habilitar «Revisar cambios»' : blocked ? 'Corregí los campos marcados para poder revisar' : 'No se aplican hasta que los confirmás.'}
    >
      <Button
        type="button"
        variant="outline"
        className="min-h-11"
        disabled={idle}
        onClick={() => {
          ficha.discard();
          toast.success('Cambios descartados');
        }}
      >
        Descartar
      </Button>
      <Button type="button" variant="primary" className="min-h-11" disabled={idle || blocked} onClick={() => ficha.setStep('changes')}>
        Revisar cambios
      </Button>
    </StickyActionBar>
  );
}

export function FichaReview({ ficha, rows, consequence, failure, applying, onApply }) {
  const confirming = ficha.step === 'confirm';
  const count = `${rows.length} ${rows.length === 1 ? 'cambio' : 'cambios'}`;
  return (
    <FichaCard title={confirming ? `¿Aplicar ${count}?` : 'Revisar cambios'} description={`Paso ${confirming ? 2 : 1} de 2`}>
      <Stepper pasos={STEPS} pasoActual={ficha.step} />
      {confirming ? <p className="text-size-13 text-ink-soft">{consequence}</p> : <ChangesTable rows={rows} />}
      {failure && (
        <Notice tone="danger" icon={AlertCircle} title={failure.title} role="alert">
          {failure.message} Tus cambios siguen acá.
        </Notice>
      )}
      <div className="flex flex-wrap justify-end gap-2">
        <Button variant="outline" className={ACTION_BUTTON} disabled={applying} onClick={() => ficha.setStep(confirming ? 'changes' : null)}>
          {confirming ? 'Volver' : 'Volver a editar'}
        </Button>
        {confirming ? (
          <Button variant="primary" className={ACTION_BUTTON} loading={applying} onClick={onApply}>Aplicar cambios</Button>
        ) : (
          <Button variant="primary" className={ACTION_BUTTON} onClick={() => ficha.setStep('confirm')}>Siguiente</Button>
        )}
      </div>
    </FichaCard>
  );
}

export function EditingStatus({ editing, readOnly }) {
  if (editing) return <StatusPill tone="accent">Editando</StatusPill>;
  return readOnly ? <StatusPill tone="neutral" icon={null}>Solo lectura</StatusPill> : null;
}
