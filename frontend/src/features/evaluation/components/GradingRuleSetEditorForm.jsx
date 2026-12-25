import { ShieldCheck } from 'lucide-react';
import ConfirmActionDialog from '@/components/ConfirmActionDialog';
import { FieldError } from '@/components/FieldError';
import { Notice } from '@/components/Notice';
import { PageContainer } from '@/components/PageContainer';
import { StatusPill } from '@/components/StatusPill';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { GradingRuleEditorCard } from '@/features/evaluation/components/GradingRuleEditorCard';
import { GradingRuleOtherwiseCard } from '@/features/evaluation/components/GradingRuleOtherwiseCard';
import { GradingRuleSetEditorBar } from '@/features/evaluation/components/GradingRuleSetEditorBar';
import { GradingRuleSetReviewDialog } from '@/features/evaluation/components/GradingRuleSetReviewDialog';
import { useGradingRuleSetDraft } from '@/features/evaluation/hooks/useGradingRuleSetDraft';
import { SET_NAME_FIELD_ID, addRule, instanceOptionsFor, moveRule, removeRule, replaceRule } from '@/features/evaluation/lib/gradingRuleSetForm';
import { statusPresentationOf, versionNumberOf } from '@/features/evaluation/lib/gradingRuleSetLabels';

function focusField(fieldId) {
  document.getElementById(fieldId)?.focus();
}

function ErrorSummary({ errors }) {
  const count = errors.length;
  return (
    <Notice tone="danger" role="alert" tabIndex={-1} title={`Hay ${count === 1 ? '1 cosa' : `${count} cosas`} para corregir:`}>
      <ul className="mt-1 flex list-disc flex-col gap-0.5 pl-5">
        {errors.map((error) => (
          <li key={error.fieldId}>
            <Button type="button" variant="link" className="h-auto p-0 text-left" onClick={() => focusField(error.fieldId)}>
              {error.message}
            </Button>
          </li>
        ))}
      </ul>
    </Notice>
  );
}

function ConflictNotice({ onShowTheirVersion, onKeepChanges }) {
  return (
    <Notice tone="warning" role="alert" title="Otra persona cambió este conjunto mientras lo editabas.">
      <div className="mt-2 flex flex-wrap gap-2">
        <Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={onShowTheirVersion}>
          Ver su versión
        </Button>
        <Button type="button" variant="outline" className="min-h-11 md:min-h-8" onClick={onKeepChanges}>
          Recargar y rehacer mis cambios
        </Button>
      </div>
    </Notice>
  );
}

function FixedRuleRow() {
  return (
    <div className="flex items-start gap-3 rounded-card border border-dashed border-border bg-table-head p-4">
      <ShieldCheck className="mt-0.5 size-5 shrink-0 text-ink-soft" aria-hidden="true" />
      <div className="flex flex-col gap-1">
        <span className="text-size-14 font-semibold text-ink">Siempre, antes que cualquier regla</span>
        <span className="text-size-13 text-ink">Con deuda vencida o documentación incompleta, el alumno no promociona.</span>
        <span className="text-size-12-5 text-ink-soft">Es fija. Se aplica aunque las notas alcancen.</span>
      </div>
    </div>
  );
}

function ReadOnlyBar({ onCopy, onBack }) {
  return (
    <StickyActionBar
      compact="menu"
      aria-label="Acciones del conjunto dado de baja"
      summary={<span className="text-size-14 font-semibold text-ink-faint">Solo lectura</span>}
      primary={{ label: 'Copiar y editar', onClick: onCopy }}
      secondary={[{ key: 'back', label: 'Volver al listado', onSelect: onBack }]}
    />
  );
}

function DetailsCard({ name, nameError, disabled, onNameChange }) {
  return (
    <section className="flex flex-col gap-4 rounded-card border border-border bg-surface p-4">
      <h2 className="text-size-16 font-semibold text-ink">Datos del conjunto</h2>
      <div className="grid gap-4 md:grid-cols-2">
        <div className="flex flex-col gap-1.5">
          <Label htmlFor={SET_NAME_FIELD_ID}>Nombre</Label>
          <Input
            id={SET_NAME_FIELD_ID}
            type="text"
            value={name}
            disabled={disabled}
            className="min-h-11 md:min-h-9"
            aria-invalid={nameError ? true : undefined}
            aria-describedby={nameError ? `${SET_NAME_FIELD_ID}-error` : undefined}
            onChange={(event) => onNameChange(event.target.value)}
          />
          <FieldError id={`${SET_NAME_FIELD_ID}-error`}>{nameError}</FieldError>
        </div>
        <div className="flex flex-col gap-1.5">
          <span className="text-size-13 font-medium text-ink-soft">Rige desde</span>
          <div className="flex min-h-11 items-center gap-2 md:min-h-9">
            <b className="font-semibold text-ink">Próximo ciclo</b>
          </div>
        </div>
      </div>
    </section>
  );
}

function RulesCard({ rules, messageFor, disabled, onRulesChange }) {
  const instanceOptions = instanceOptionsFor(rules);
  const movableCount = rules.length - 1;
  const otherwiseIndex = rules.length - 1;
  return (
    <section className="flex flex-col gap-4 rounded-card border border-border bg-surface p-4">
      <div className="flex flex-col gap-1">
        <h2 className="text-size-16 font-semibold text-ink">Reglas, en orden</h2>
        <p className="text-size-13 text-ink-soft">Gana la primera que se cumple.</p>
      </div>
      <FixedRuleRow />
      {rules.slice(0, movableCount).map((rule, index) => (
        <GradingRuleEditorCard
          key={rule.key}
          rule={rule}
          index={index}
          ruleNumber={index + 1}
          canMoveUp={index > 0}
          canMoveDown={index < movableCount - 1}
          instanceOptions={instanceOptions}
          messageFor={messageFor}
          disabled={disabled}
          onChange={(nextRule) => onRulesChange((current) => replaceRule(current, index, () => nextRule))}
          onMove={(direction) => onRulesChange((current) => moveRule(current, index, direction))}
          onRemove={() => onRulesChange((current) => removeRule(current, index))}
        />
      ))}
      {rules.length > 0 && (
        <GradingRuleOtherwiseCard
          rule={rules[otherwiseIndex]}
          index={otherwiseIndex}
          ruleNumber={rules.length}
          disabled={disabled}
          onChange={(nextRule) => onRulesChange((current) => replaceRule(current, otherwiseIndex, () => nextRule))}
        />
      )}
      {!disabled && (
        <Button type="button" variant="outline" className="min-h-11 w-fit md:min-h-9" onClick={() => onRulesChange(addRule)}>
          + Agregar regla
        </Button>
      )}
    </section>
  );
}

export function GradingRuleSetEditorForm({ detail, reloadDetail, readOnly = false, onCopy, onBack }) {
  const editor = useGradingRuleSetDraft({ detail, reloadDetail });
  const messageFor = (fieldId) => editor.errors.find((error) => error.fieldId === fieldId)?.message;
  const status = statusPresentationOf(detail);

  function reviewOrFocus() {
    if (editor.blocked) return editor.focusFirstError();
    return editor.setReviewOpen(true);
  }

  function cancel() {
    if (editor.dirty) return editor.setDiscardOpen(true);
    return editor.leaveEditor();
  }

  return (
    <PageContainer
      title={editor.form.name || 'Nuevo conjunto'}
      description={readOnly ? 'Este conjunto está dado de baja: se puede mirar y copiar, no editar.' : undefined}
    >
      <div className="flex flex-col gap-4">
        <div className="flex flex-wrap items-center gap-2">
          <StatusPill tone={status.tone}>{status.label}</StatusPill>
          <StatusPill tone="neutral">Versión {versionNumberOf(detail)}</StatusPill>
        </div>
        {editor.conflict && <ConflictNotice onShowTheirVersion={editor.showTheirVersion} onKeepChanges={editor.keepChangesAfterReload} />}
        {editor.failureMessage && (
          <Notice tone="danger" role="alert">
            {editor.failureMessage}
          </Notice>
        )}
        {detail.status === 'ACTIVE' && !readOnly && (
          <Notice tone="warning">Está activo: los cambios rigen desde el próximo ciclo. Los cierres ya confirmados no se recalculan.</Notice>
        )}
        {editor.errors.length > 0 && <ErrorSummary errors={editor.errors} />}
        <DetailsCard name={editor.form.name} nameError={messageFor(SET_NAME_FIELD_ID)} disabled={readOnly} onNameChange={editor.updateName} />
        <RulesCard rules={editor.rules} messageFor={messageFor} disabled={readOnly} onRulesChange={editor.updateRules} />
        {!readOnly && (
          <GradingRuleSetEditorBar
            changeCount={editor.changeCount}
            blocked={editor.blocked}
            errorCount={editor.errorCount}
            busy={editor.busy}
            dirty={editor.dirty}
            hasDraft={editor.hasDraft}
            onReview={reviewOrFocus}
            onSaveDraft={editor.saveDraft}
            onPractice={editor.openPracticeWithExamples}
            onCancel={cancel}
          />
        )}
        {readOnly && <ReadOnlyBar onCopy={onCopy} onBack={onBack} />}
      </div>
      <GradingRuleSetReviewDialog
        open={editor.reviewOpen}
        onOpenChange={editor.setReviewOpen}
        name={editor.form.name}
        rows={editor.rows}
        versionNumber={editor.versionNumber}
        publishing={editor.publishing}
        onPublish={editor.publish}
      />
      <ConfirmActionDialog
        open={editor.discardOpen}
        onOpenChange={editor.setDiscardOpen}
        title="¿Descartar los cambios?"
        description="Tenés cambios sin guardar. Si salís ahora, se pierden."
        confirmLabel="Descartar y salir"
        cancelLabel="Seguir editando"
        onConfirm={editor.leaveEditor}
      />
    </PageContainer>
  );
}
