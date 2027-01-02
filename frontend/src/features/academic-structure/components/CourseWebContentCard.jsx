import { useEffect, useState } from 'react';
import { ArrowDown, ArrowUp, ChevronDown, Pencil, Plus, Trash2 } from 'lucide-react';
import { LoadErrorState } from '@/components/LoadErrorState';
import { Skeleton } from '@/components/Skeleton';
import { StatusPill } from '@/components/StatusPill';
import { Button } from '@/components/ui/button';
import { Checkbox } from '@/components/ui/checkbox';
import { Collapsible, CollapsibleContent, CollapsibleTrigger } from '@/components/ui/collapsible';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { Switch } from '@/components/ui/switch';
import { Textarea } from '@/components/ui/textarea';
import { toast } from '@/components/ui/toast-store';
import { FichaCard, FichaReview } from '@/features/academic-structure/components/OfferingFicha';
import { useCourseWebContent, useUpdateCourseWebContent } from '@/features/academic-structure/hooks/useCourseWebContent';
import {
  SECTION_TITLES,
  buildWebChangeRows,
  toWebDraft,
  toWebPayload,
  validateWebDraft,
} from '@/features/academic-structure/lib/courseWebContent';
import { EDIT_LOCK_HINT_ID } from '@/features/academic-structure/lib/editLock';
import { describeSaveError } from '@/features/academic-structure/lib/offeringForm';
import { cn } from '@/lib/utils';

const TOUCH = 'min-h-11 md:min-h-8';

export function CourseWebContentCard({ courseId, course, locked, onDirtyChange }) {
  const { data: content, isError, error, refetch } = useCourseWebContent(courseId);
  const update = useUpdateCourseWebContent(courseId);
  const [draft, setDraft] = useState(null);
  const [step, setStep] = useState(null);
  const [failure, setFailure] = useState(null);

  const editing = draft !== null;
  const rows = editing && content ? buildWebChangeRows(content, draft) : [];
  const errors = editing ? validateWebDraft(draft) : {};
  const dirty = rows.length > 0;

  useEffect(() => {
    onDirtyChange?.(dirty);
    return () => onDirtyChange?.(false);
  }, [dirty, onDirtyChange]);

  function stop() {
    setDraft(null);
    setStep(null);
    setFailure(null);
  }

  async function apply() {
    setFailure(null);
    try {
      await update.mutateAsync(toWebPayload(draft));
      stop();
      toast.success('Contenido web guardado');
    } catch (cause) {
      setFailure({ title: 'No pudimos guardar el contenido web', message: describeSaveError(cause, 'Probá de nuevo.').message });
    }
  }

  if (!content) {
    return (
      <FichaCard title="Web">
        {isError ? <LoadErrorState error={error} onRetry={refetch} resource="el contenido web" /> : <Skeleton className="h-24 w-full rounded-card" />}
      </FichaCard>
    );
  }

  if (editing && step) {
    return (
      <FichaReview
        ficha={{ step, setStep: (next) => { setFailure(null); setStep(next); } }}
        rows={rows}
        consequence={course.visibleInCatalog
          ? 'El curso está en el catálogo: la web toma estos datos apenas los publique el sitio.'
          : 'El curso no está en el catálogo: nada de esto se publica todavía.'}
        failure={failure}
        applying={update.isPending}
        onApply={apply}
      />
    );
  }

  const values = draft ?? toWebDraft(content);
  const change = (key, value) => setDraft((current) => ({ ...current, [key]: value }));

  function changeFaq(index, key, value) {
    change('faqs', draft.faqs.map((faq, position) => (position === index ? { ...faq, [key]: value } : faq)));
  }

  function moveSection(index, offset) {
    const sections = [...draft.sections];
    [sections[index], sections[index + offset]] = [sections[index + offset], sections[index]];
    change('sections', sections);
  }

  function text(key, label, { maxLength, area, hint } = {}) {
    const id = `course-web-${key}`;
    const Control = area ? Textarea : Input;
    return (
      <div className="flex flex-col gap-1.5">
        <Label htmlFor={id}>{label}</Label>
        {editing ? (
          <Control
            id={id}
            value={values[key]}
            maxLength={maxLength}
            aria-invalid={!!errors[key]}
            onChange={(event) => change(key, event.target.value)}
          />
        ) : (
          <p id={id} className="whitespace-pre-line text-size-13 text-ink">{values[key] || '—'}</p>
        )}
        {editing && (errors[key] || hint) && (
          <p className={cn('text-size-12', errors[key] ? 'text-danger' : 'text-ink-faint')}>{errors[key] ?? hint}</p>
        )}
      </div>
    );
  }

  function flag(key, label) {
    return (
      <label className="flex min-h-11 items-center gap-2 text-size-13 text-ink">
        <Checkbox checked={values[key]} disabled={!editing} onCheckedChange={(checked) => change(key, checked === true)} />
        {label}
      </label>
    );
  }

  const sectionBodies = {
    HOW_IT_IS_STUDIED: {
      complete: !!values.howItIsStudied,
      body: (
        <>
          {text('howItIsStudied', 'Texto', { maxLength: 2000, area: true })}
          {text('practicePlaces', 'Lugares de práctica', { maxLength: 500 })}
          {text('planNote', 'Aclaración del plan', { maxLength: 500 })}
        </>
      ),
    },
    STUDY_PLAN: {
      complete: null,
      body: <p className="text-size-13 text-ink-soft">Sale del temario del curso.</p>,
    },
    CERTIFICATE_AND_OUTCOMES: {
      complete: !!(course.awardedTitle && course.audienceAndOutcomes),
      body: (
        <p className="text-size-13 text-ink-soft">Sale de «Título que otorga» y «A quién va dirigido y qué se aprende» de esta ficha.</p>
      ),
    },
    FAQ: {
      complete: values.faqs.length > 0,
      body: (
        <>
          {values.faqs.map((faq, index) => (editing ? (
            <div key={index} className="flex flex-col gap-2 rounded-card border border-border p-3">
              <Input aria-label={`Pregunta ${index + 1}`} value={faq.question} maxLength={200} onChange={(event) => changeFaq(index, 'question', event.target.value)} />
              <Textarea aria-label={`Respuesta ${index + 1}`} value={faq.answer} maxLength={1000} onChange={(event) => changeFaq(index, 'answer', event.target.value)} />
              <Button variant="outline" size="sm" className={cn(TOUCH, 'self-end')} onClick={() => change('faqs', draft.faqs.filter((_, position) => position !== index))}>
                <Trash2 className="mr-1.5 h-3.5 w-3.5" />
                Quitar pregunta {index + 1}
              </Button>
            </div>
          ) : (
            <div key={index}>
              <b className="text-size-13 text-ink">{faq.question}</b>
              <p className="text-size-13 text-ink-soft">{faq.answer}</p>
            </div>
          )))}
          {errors.faqs && <p className="text-size-12 text-danger">{errors.faqs}</p>}
          {editing && draft.faqs.length < 20 && (
            <Button variant="outline" size="sm" className={cn(TOUCH, 'self-start')} onClick={() => change('faqs', [...draft.faqs, { question: '', answer: '' }])}>
              <Plus className="mr-1.5 h-3.5 w-3.5" />
              Agregar pregunta
            </Button>
          )}
        </>
      ),
    },
  };

  return (
    <FichaCard title="Web" description="Lo que la web del instituto muestra de este curso.">
      {text('tagline', 'Frase corta', { maxLength: 160 })}
      {text('slug', 'Dirección de la página', { maxLength: 80, hint: 'Si la cambiás, dejan de funcionar los enlaces compartidos.' })}
      <div className="flex flex-wrap gap-x-6">
        {flag('featured', 'Destacar en la portada')}
        {flag('showSeats', 'Mostrar cupos')}
      </div>
      <div className="flex flex-col">
        {values.sections.map(({ key, visible }, index) => {
          const { complete, body } = sectionBodies[key];
          const title = SECTION_TITLES[key];
          return (
            <Collapsible key={key} className="border-t border-border">
              <CollapsibleTrigger className="group flex min-h-11 w-full cursor-pointer items-center justify-between gap-3 py-2 text-left">
                <b className="text-size-13 text-ink">{title}</b>
                <span className="flex items-center gap-2">
                  {!visible && <StatusPill tone="neutral" icon={null}>Oculta</StatusPill>}
                  {complete !== null && (
                    <StatusPill tone={complete ? 'success' : 'neutral'} icon={null}>{complete ? 'Completa' : 'Vacía'}</StatusPill>
                  )}
                  <ChevronDown className="h-4 w-4 text-ink-faint transition-transform group-data-[state=open]:rotate-180" />
                </span>
              </CollapsibleTrigger>
              <CollapsibleContent className="flex flex-col gap-3 pb-3">
                {body}
                {editing && (
                  <div className="flex flex-wrap items-center justify-between gap-3">
                    <label className="flex min-h-11 items-center gap-2 text-size-13 text-ink">
                      <Switch
                        checked={visible}
                        aria-label={`Mostrar en la web: ${title}`}
                        onCheckedChange={(checked) => change('sections', draft.sections.map((section) => (section.key === key ? { ...section, visible: checked } : section)))}
                      />
                      Mostrar en la web
                    </label>
                    <span className="flex gap-2">
                      <Button variant="outline" size="sm" className={TOUCH} aria-label={`Subir ${title}`} disabled={index === 0} onClick={() => moveSection(index, -1)}>
                        <ArrowUp className="h-3.5 w-3.5" />
                      </Button>
                      <Button variant="outline" size="sm" className={TOUCH} aria-label={`Bajar ${title}`} disabled={index === values.sections.length - 1} onClick={() => moveSection(index, 1)}>
                        <ArrowDown className="h-3.5 w-3.5" />
                      </Button>
                    </span>
                  </div>
                )}
              </CollapsibleContent>
            </Collapsible>
          );
        })}
      </div>
      <div className="flex flex-wrap justify-end gap-2">
        {editing ? (
          <>
            <Button variant="outline" className={TOUCH} onClick={stop}>Salir sin guardar</Button>
            <Button variant="primary" className={TOUCH} disabled={!dirty || Object.keys(errors).length > 0} onClick={() => setStep('changes')}>
              Revisar cambios
            </Button>
          </>
        ) : (
          <Button
            variant="outline"
            className={TOUCH}
            disabled={locked}
            aria-describedby={locked ? EDIT_LOCK_HINT_ID : undefined}
            onClick={() => setDraft(toWebDraft(content))}
          >
            <Pencil className="mr-1.5 h-3.5 w-3.5" />
            Editar contenido web
          </Button>
        )}
      </div>
    </FichaCard>
  );
}
