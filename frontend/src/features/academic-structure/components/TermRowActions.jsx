import { Button } from '@/components/ui/button';
import { TERM_ACTIONS, termPhaseOf } from '@/features/academic-structure/lib/terms';

function RowButton({ term, label, onClick }) {
  return (
    <Button type="button" variant="outline" size="sm" aria-label={`${label}: ${term.description} ${term.year}`} onClick={onClick}>
      {label}
    </Button>
  );
}

export function TermRowActions({ term, onEdit, onAction }) {
  const managesEnrollment = term.status === 'ACTIVE' && termPhaseOf(term) !== 'closed';
  return (
    <div className="flex flex-wrap justify-end gap-2">
      <RowButton term={term} label="Editar" onClick={() => onEdit(term)} />
      {managesEnrollment && <RowButton term={term} label="Abrir inscripción" onClick={() => onAction(term, 'open')} />}
      {managesEnrollment && <RowButton term={term} label="Cerrar inscripción" onClick={() => onAction(term, 'close')} />}
      {managesEnrollment && term.enrollmentOverride && (
        <RowButton term={term} label="Quitar apertura manual" onClick={() => onAction(term, 'clear')} />
      )}
      <RowButton
        term={term}
        label={term.status === 'ACTIVE' ? 'Desactivar' : 'Activar'}
        onClick={() => onAction(term, 'toggle')}
      />
    </div>
  );
}
