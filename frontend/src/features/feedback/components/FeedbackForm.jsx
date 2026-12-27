import { useId, useRef } from 'react';
import { TriangleAlert, WifiOff } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { RadioGroup, RadioGroupItem } from '@/components/ui/radio-group';
import { Textarea } from '@/components/ui/textarea';
import { FieldError } from '@/components/FieldError';
import { Notice } from '@/components/Notice';
import { FeedbackCapturePreview } from './FeedbackCapturePreview';
import { FeedbackImageAttachments } from './FeedbackImageAttachments';
import { FeedbackSentDetails } from './FeedbackSentDetails';

function describedBy(hintId, errorId, error) {
  return error ? `${errorId} ${hintId}` : hintId;
}

function ScreenChoice({ value, label }) {
  const id = useId();
  return (
    <label
      htmlFor={id}
      className="flex min-h-11 cursor-pointer items-center gap-2 rounded-control border border-border bg-surface px-3 text-size-14 font-semibold has-checked:border-primary has-checked:bg-accent-soft has-checked:text-accent-ink"
    >
      <RadioGroupItem id={id} value={value} />
      {label}
    </label>
  );
}

function ScreenQuestion({ form, screen }) {
  if (!form.screenDetected) {
    return (
      <fieldset className="flex flex-col gap-2">
        <legend className="mb-1.5 text-size-14 font-semibold">¿Es sobre esta pantalla?</legend>
        <Notice tone="warning" icon={TriangleAlert}>
          No pudimos detectar la pantalla. Se envía como feedback general.
        </Notice>
        <RadioGroup value="no" className="grid gap-2 sm:grid-cols-2">
          <ScreenChoice value="no" label="No, es en general" />
        </RadioGroup>
      </fieldset>
    );
  }
  return (
    <fieldset className="flex flex-col gap-2">
      <legend className="mb-1.5 text-size-14 font-semibold">¿Es sobre esta pantalla?</legend>
      <RadioGroup
        value={form.aboutScreenChoice ? 'yes' : 'no'}
        onValueChange={(value) => form.setAboutScreenChoice(value === 'yes')}
        className="grid gap-2 sm:grid-cols-2"
      >
        <ScreenChoice value="yes" label={`Sí, sobre «${screen.name}»`} />
        <ScreenChoice value="no" label="No, es en general" />
      </RadioGroup>
    </fieldset>
  );
}

export function FeedbackForm({ form, config, screen, onCancel, canCaptureScreen }) {
  const titleId = useId();
  const detailId = useId();
  const titleRef = useRef(null);
  const detailRef = useRef(null);
  const titleCountId = `${titleId}-count`;
  const titleErrorId = `${titleId}-error`;
  const detailCountId = `${detailId}-count`;
  const detailErrorId = `${detailId}-error`;
  const previewOpen = Boolean(form.capturedFile);

  function handleSend() {
    const firstInvalidField = form.send();
    if (firstInvalidField === 'title') titleRef.current?.focus();
    if (firstInvalidField === 'detail') detailRef.current?.focus();
  }

  return (
    <>
      <div inert={previewOpen} className="flex min-h-0 flex-1 flex-col gap-4 overflow-y-auto px-5 pb-4">
        {!form.online && (
          <Notice tone="warning" role="status" icon={WifiOff}>
            Sin conexión. Lo escrito sigue acá mientras no cierres: podés enviarlo cuando vuelva internet.
          </Notice>
        )}
        {form.submitErrorMessage && (
          <Notice tone="danger" role="alert" icon={TriangleAlert}>
            <span className="font-semibold">No pudimos enviarlo. No perdiste nada de lo escrito: reintentá.</span>
            <span className="block">{form.submitErrorMessage}</span>
          </Notice>
        )}
        <div className="flex flex-col gap-1.5">
          <Label htmlFor={titleId}>Título</Label>
          <Input
            id={titleId}
            ref={titleRef}
            maxLength={config.titleMax}
            value={form.title}
            onChange={(event) => form.setTitle(event.target.value)}
            placeholder="Ej.: No puedo guardar la nota"
            aria-invalid={Boolean(form.fieldErrors.title)}
            aria-describedby={describedBy(titleCountId, titleErrorId, form.fieldErrors.title)}
          />
          <FieldError id={titleErrorId}>{form.fieldErrors.title}</FieldError>
          <span id={titleCountId} className="self-end text-size-12 text-ink-faint tabular-nums">
            {form.title.length} / {config.titleMax}
          </span>
        </div>
        <div className="flex flex-col gap-1.5">
          <Label htmlFor={detailId}>Detalle</Label>
          <Textarea
            id={detailId}
            ref={detailRef}
            rows={4}
            maxLength={config.detailMax}
            value={form.detail}
            onChange={(event) => form.setDetail(event.target.value)}
            placeholder="Contanos qué pasó o qué te gustaría que cambie"
            aria-invalid={Boolean(form.fieldErrors.detail)}
            aria-describedby={describedBy(detailCountId, detailErrorId, form.fieldErrors.detail)}
          />
          <FieldError id={detailErrorId}>{form.fieldErrors.detail}</FieldError>
          <span id={detailCountId} className="self-end text-size-12 text-ink-faint tabular-nums">
            {form.detail.length} / {config.detailMax}
          </span>
        </div>
        <ScreenQuestion form={form} screen={screen} />
        <FeedbackImageAttachments
          images={form.images}
          canAddImage={form.canAddImage}
          config={config}
          error={form.imageError}
          captureError={form.captureError}
          captureButtonRef={form.captureButtonRef}
          onAddImage={form.addImage}
          onRemoveImage={form.removeImage}
          onCaptureScreen={canCaptureScreen ? form.captureScreen : null}
        />
        <FeedbackSentDetails />
      </div>
      <div inert={previewOpen} className="flex flex-col gap-2 border-t border-border px-5 py-3">
        <p className="text-size-13 text-ink-soft">
          Lo ve solo el equipo de la plataforma, no la dirección de tu instituto, y puede escribirte al mail de tu cuenta.
        </p>
        <div className="flex justify-end gap-2">
          <Button type="button" variant="outline" className="min-h-11" onClick={onCancel}>
            Cancelar
          </Button>
          <Button
            type="button"
            variant="primary"
            className="min-h-11"
            loading={form.isSending}
            disabled={form.sendDisabled}
            onClick={handleSend}
          >
            {form.sendLabel}
          </Button>
        </div>
      </div>
      {previewOpen && (
        <FeedbackCapturePreview previewUrl={form.capturePreviewUrl} error={form.imageError} onAttach={form.attachCapture} onDiscard={form.discardCapture} />
      )}
    </>
  );
}
