import { StatusPill } from '@/components/StatusPill';
import { StickyActionBar } from '@/components/StickyActionBar';

function summaryOf(changeCount) {
  if (changeCount === 0) return <span className="text-size-14 font-semibold text-ink-faint">Sin cambios por aplicar</span>;
  const label = changeCount === 1 ? '1 cambio por publicar' : `${changeCount} cambios por publicar`;
  return <StatusPill tone="accent">{label}</StatusPill>;
}

function hintOf({ blocked, errorCount, changeCount }) {
  if (blocked) return `Corregí los ${errorCount === 1 ? '1 error' : `${errorCount} errores`} para continuar.`;
  if (changeCount === 0) return 'Cambiá una regla para habilitar «Revisar cambios».';
  return 'Publicar crea una versión nueva que rige desde el próximo ciclo.';
}

export function GradingRuleSetEditorBar({
  changeCount,
  blocked,
  errorCount,
  busy,
  dirty,
  hasDraft,
  onReview,
  onSaveDraft,
  onPractice,
  onCancel,
}) {
  const reviewDisabled = changeCount === 0 && !blocked;
  return (
    <StickyActionBar
      compact="menu"
      aria-label="Acciones del conjunto de reglas"
      summary={summaryOf(changeCount)}
      hint={hintOf({ blocked, errorCount, changeCount })}
      busy={busy}
      primary={{
        label: 'Revisar cambios',
        onClick: reviewDisabled ? undefined : onReview,
        'aria-disabled': reviewDisabled || undefined,
      }}
      secondary={[
        { key: 'practice', label: 'Probar con notas de ejemplo', onSelect: onPractice },
        ...(hasDraft ? [{ key: 'save', label: 'Guardar borrador', onSelect: onSaveDraft, disabled: busy || !dirty }] : []),
        { key: 'cancel', label: 'Cancelar', onSelect: onCancel },
      ]}
    />
  );
}
