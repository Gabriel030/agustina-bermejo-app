import { useState } from 'react';
import { Controller, useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { TriangleAlert } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { DatePicker } from '@/components/DatePicker';
import { Notice } from '@/components/Notice';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Textarea } from '@/components/ui/textarea';
import { toast } from '@/components/ui/toast-store';
import { FormField, SelectField } from '@/features/academic-structure/components/FormField';
import { useLinkCurriculumPlanResolution, useSaveAcademicResolution } from '@/features/academic-structure/hooks/useAcademicResolutions';
import {
  missingPlanFieldsForLink,
  resolutionFormDefaults,
  resolutionIdOf,
  toAcademicResolutionRequest,
} from '@/features/academic-structure/lib/resolutionPlan';

const NO_REFERENCE = 'NONE';
const NEW_RESOLUTION = 'NEW';
const REQUIRED_MESSAGE = 'Completá este dato.';

const resolutionSchema = z
  .object({
    number: z.string().trim().min(1, REQUIRED_MESSAGE),
    issuer: z.string().trim().min(1, REQUIRED_MESSAGE),
    issuedOn: z.string().min(1, REQUIRED_MESSAGE),
    effectiveFrom: z.string().min(1, REQUIRED_MESSAGE),
    supersedesResolutionId: z.string(),
    rectifiesResolutionId: z.string(),
    transitionClause: z.string().max(4000),
    notes: z.string().max(500, 'Las notas no pueden superar los 500 caracteres.'),
  })
  .refine((values) => !values.effectiveFrom || !values.issuedOn || values.effectiveFrom >= values.issuedOn, {
    message: 'La vigencia no puede ser anterior a la fecha de emisión.',
    path: ['effectiveFrom'],
  });

export function PlanResolutionForm({ plan, resolution, resolutions, canManage, onSaved }) {
  const currentResolutionId = resolutionIdOf(plan);
  const unlinkedResolutions = currentResolutionId === null ? resolutions.filter((item) => item.status === 'DRAFT' && item.plans.length === 0) : [];
  const initialResolution = resolution ?? (unlinkedResolutions.length === 1 ? unlinkedResolutions[0] : null);
  const [savedResolution, setSavedResolution] = useState(initialResolution);
  const missingPlanFields = missingPlanFieldsForLink(plan);
  const linkBlocked = currentResolutionId === null && missingPlanFields.length > 0;
  const form = useForm({
    resolver: zodResolver(resolutionSchema),
    defaultValues: resolutionFormDefaults(initialResolution),
  });
  const pickUnlinkedResolution = (value) => {
    const picked = unlinkedResolutions.find((item) => String(item.id) === value) ?? null;
    setSavedResolution(picked);
    form.reset(resolutionFormDefaults(picked));
  };
  const saveResolution = useSaveAcademicResolution();
  const linkPlan = useLinkCurriculumPlanResolution(plan.id);
  const isSaving = saveResolution.isPending || linkPlan.isPending;
  const referenceOptions = [
    { value: NO_REFERENCE, label: 'Ninguna' },
    ...resolutions
      .filter((item) => item.id !== savedResolution?.id)
      .map((item) => ({ value: String(item.id), label: `Resolución ${item.number} (${item.issuer})` })),
  ];
  const errors = form.formState.errors;

  async function submit(values) {
    try {
      const saved = await saveResolution.mutateAsync({
        resolutionId: savedResolution?.id ?? null,
        body: toAcademicResolutionRequest(values),
      });
      setSavedResolution(saved);
      if (saved.id === currentResolutionId) {
        toast.success('Resolución guardada');
        onSaved(saved);
        return;
      }
      if (linkBlocked) {
        toast.warning('La resolución quedó guardada. Completá los datos del plan para vincularla.');
        return;
      }
      await linkPlan.mutateAsync({ plan, resolutionId: saved.id });
      toast.success('Resolución guardada');
      onSaved(saved);
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  return (
    <form className="flex flex-col gap-5" onSubmit={form.handleSubmit(submit)} noValidate aria-label="Datos de la resolución">
      {unlinkedResolutions.length > 0 && (
        <SelectField
          id="resolution-unlinked-pick"
          label="Resolución cargada sin vincular"
          value={savedResolution ? String(savedResolution.id) : NEW_RESOLUTION}
          onChange={pickUnlinkedResolution}
          options={[
            { value: NEW_RESOLUTION, label: 'Nueva resolución' },
            ...unlinkedResolutions.map((item) => ({ value: String(item.id), label: `Resolución ${item.number} (${item.issuer})` })),
          ]}
          disabled={!canManage}
        />
      )}
      {linkBlocked && (
        <Notice tone="warning" role="alert" title="Faltan datos del plan para vincular la resolución" icon={TriangleAlert}>
          Completá en Carrera → Plan de estudios: {missingPlanFields.join(', ')}. Al guardar, la resolución queda cargada aunque el plan siga incompleto. Cuando completes esos datos, volvé a guardar esta pantalla para vincularla.
        </Notice>
      )}
      <div className="grid gap-5 md:grid-cols-2">
        <FormField id="resolution-number" label="Número" error={errors.number?.message}>
          <Input id="resolution-number" aria-invalid={!!errors.number} disabled={!canManage} placeholder="2020/25" {...form.register('number')} />
        </FormField>
        <FormField id="resolution-issuer" label="Organismo" error={errors.issuer?.message}>
          <Input id="resolution-issuer" aria-invalid={!!errors.issuer} disabled={!canManage} {...form.register('issuer')} />
        </FormField>
        <FormField id="resolution-issued-on" label="Fecha de emisión" error={errors.issuedOn?.message}>
          <Controller
            control={form.control}
            name="issuedOn"
            render={({ field }) => (
              <DatePicker id="resolution-issued-on" value={field.value} onChange={field.onChange} disabled={!canManage} aria-invalid={!!errors.issuedOn} />
            )}
          />
        </FormField>
        <FormField
          id="resolution-effective-from"
          label="Rige desde"
          error={errors.effectiveFrom?.message}
          hint="Los ingresantes desde esa fecha entran directo en este plan."
        >
          <Controller
            control={form.control}
            name="effectiveFrom"
            render={({ field }) => (
              <DatePicker id="resolution-effective-from" value={field.value} onChange={field.onChange} disabled={!canManage} aria-invalid={!!errors.effectiveFrom} />
            )}
          />
        </FormField>
        <Controller
          control={form.control}
          name="supersedesResolutionId"
          render={({ field }) => (
            <SelectField
              id="resolution-supersedes"
              label="Reemplaza a"
              value={field.value}
              onChange={field.onChange}
              options={referenceOptions}
              disabled={!canManage}
            />
          )}
        />
        <Controller
          control={form.control}
          name="rectifiesResolutionId"
          render={({ field }) => (
            <SelectField
              id="resolution-rectifies"
              label="Rectifica el anexo de"
              value={field.value}
              onChange={field.onChange}
              options={referenceOptions}
              disabled={!canManage}
            />
          )}
        />
      </div>
      <FormField id="resolution-transition" label="Qué dice sobre quienes ya cursan" optional>
        <Textarea id="resolution-transition" rows={3} disabled={!canManage} {...form.register('transitionClause')} />
      </FormField>
      <FormField id="resolution-notes" label="Notas" optional error={errors.notes?.message}>
        <Input id="resolution-notes" disabled={!canManage} {...form.register('notes')} />
      </FormField>
      {canManage && (
        <div className="flex justify-end">
          <Button type="submit" variant="primary" loading={isSaving}>
            Guardar y continuar
          </Button>
        </div>
      )}
    </form>
  );
}
