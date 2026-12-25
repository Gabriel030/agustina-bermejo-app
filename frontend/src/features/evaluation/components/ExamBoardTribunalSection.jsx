import { useState } from 'react';
import { Plus, X } from 'lucide-react';
import { describeError } from '@/api/describeError';
import { Card } from '@/components/Card';
import { FieldError } from '@/components/FieldError';
import { Notice } from '@/components/Notice';
import { ReadOnlyNotice } from '@/components/ReadOnlyNotice';
import { StickyActionBar } from '@/components/StickyActionBar';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { NativeSelect, NativeSelectOption } from '@/components/ui/native-select';
import { toast } from '@/components/ui/toast-store';
import { useInstructores } from '../hooks/useMesasDeExamen';
import { useReplaceTribunal, useUpdateBookAndFolio } from '../hooks/useExamBoardTribunal';
import {
  boardEditDraft,
  bookAndFolioPayload,
  isBookAndFolioChanged,
  isTribunalChanged,
  tribunalPayload,
  validateTribunalDraft,
} from '../lib/examBoardTribunal';
import { TribunalChangesHistory } from './TribunalChangesHistory';

const TOUCH_SELECT = '[&_select]:h-11 md:[&_select]:h-8';
const TOUCH_INPUT = 'min-h-11 md:min-h-8';

function InstructorSelect({ id, value, onChange, instructors, invalid, errorId, label }) {
  return (
    <NativeSelect className={TOUCH_SELECT} id={id} value={value} onChange={(event) => onChange(event.target.value)} aria-label={label} aria-invalid={invalid || undefined} aria-describedby={invalid ? errorId : undefined}>
      <NativeSelectOption value="">Elegí un docente</NativeSelectOption>
      {instructors.map((instructor) => (
        <NativeSelectOption key={instructor.id} value={String(instructor.id)}>
          {instructor.name}
        </NativeSelectOption>
      ))}
    </NativeSelect>
  );
}

function TribunalReadOnly({ board }) {
  const members = board.tribunalMembers ?? [];
  const president = members.find((member) => member.role === 'PRESIDENT');
  const vocals = members.filter((member) => member.role === 'MEMBER');
  return (
    <dl className="grid gap-x-6 gap-y-2 text-size-14 sm:grid-cols-[8rem_1fr]">
      <dt className="text-size-13 font-medium text-ink-faint">Presidente</dt>
      <dd className="text-ink">{president?.name ?? 'Sin asignar'}</dd>
      <dt className="text-size-13 font-medium text-ink-faint">Vocales</dt>
      <dd className="text-ink">{vocals.length > 0 ? vocals.map((vocal) => vocal.name).join(', ') : 'Sin vocales'}</dd>
    </dl>
  );
}

export function ExamBoardTribunalSection({ board, tribunalReason, bookReason }) {
  const { data: instructors } = useInstructores();
  const replaceTribunal = useReplaceTribunal(board.id);
  const updateBookAndFolio = useUpdateBookAndFolio(board.id);
  const saved = boardEditDraft(board);
  const [edits, setEdits] = useState({});
  const [showErrors, setShowErrors] = useState(false);
  const [saveError, setSaveError] = useState(null);
  const draft = { ...saved, ...edits };

  const tribunalEditable = !tribunalReason;
  const bookEditable = !bookReason;
  const validation = validateTribunalDraft(draft);
  const tribunalChanged = tribunalEditable && isTribunalChanged(saved, draft);
  const bookChanged = bookEditable && isBookAndFolioChanged(saved, draft);
  const pendingChanges = Number(tribunalChanged) + Number(bookChanged);
  const options = instructors ?? [];
  const saving = replaceTribunal.isPending || updateBookAndFolio.isPending;
  const errors = showErrors ? validation : { president: null, members: [] };

  function edit(changes) {
    setEdits((current) => ({ ...current, ...changes }));
    setSaveError(null);
  }

  function discard() {
    setEdits({});
    setShowErrors(false);
    setSaveError(null);
  }

  function addMember() {
    edit({ memberIds: [...draft.memberIds, ''] });
  }

  function changeMember(index, value) {
    edit({ memberIds: draft.memberIds.map((id, position) => (position === index ? value : id)) });
  }

  function removeMember(index) {
    edit({ memberIds: draft.memberIds.filter((_, position) => position !== index) });
  }

  async function save() {
    setShowErrors(true);
    if (tribunalChanged && validation.hasErrors) return;
    setSaveError(null);
    try {
      if (tribunalChanged) await replaceTribunal.mutateAsync(tribunalPayload(draft));
      if (bookChanged) await updateBookAndFolio.mutateAsync(bookAndFolioPayload(draft));
      setEdits({});
      setShowErrors(false);
      toast.success('Cambios guardados.');
    } catch (error) {
      setSaveError(describeError(error).message);
    }
  }

  return (
    <>
      <Card className="flex flex-col gap-4 p-4">
        <h3 className="font-heading text-size-16 font-semibold text-ink">Tribunal</h3>
        {tribunalReason && <ReadOnlyNotice>{tribunalReason}</ReadOnlyNotice>}
        {tribunalEditable ? (
          <>
            <div className="flex flex-col gap-1.5">
              <Label htmlFor="tribunal-president">
                Presidente <span aria-hidden="true" className="text-danger">*</span>
              </Label>
              <InstructorSelect
                id="tribunal-president"
                value={draft.presidentId}
                onChange={(value) => edit({ presidentId: value })}
                instructors={options}
                invalid={Boolean(errors.president)}
                errorId="tribunal-president-error"
              />
              <FieldError id="tribunal-president-error">{errors.president}</FieldError>
            </div>
            <div className="flex flex-col gap-2">
              <span className="text-size-14 font-medium text-ink">Vocales</span>
              {draft.memberIds.length === 0 && <p className="text-size-13 text-ink-faint">Sin vocales.</p>}
              {draft.memberIds.map((memberId, index) => (
                <div key={index} className="flex flex-col gap-1">
                  <div className="flex items-center gap-2">
                    <InstructorSelect
                      value={memberId}
                      onChange={(value) => changeMember(index, value)}
                      instructors={options}
                      label={`Vocal ${index + 1}`}
                      invalid={Boolean(errors.members[index])}
                      errorId={`tribunal-member-${index}-error`}
                    />
                    <Button type="button" variant="outline" size="sm" className="min-h-11 shrink-0 md:min-h-8" aria-label={`Quitar al vocal ${index + 1}`} onClick={() => removeMember(index)}>
                      <X aria-hidden="true" />
                      Quitar
                    </Button>
                  </div>
                  <FieldError id={`tribunal-member-${index}-error`}>{errors.members[index]}</FieldError>
                </div>
              ))}
              <Button type="button" variant="outline" size="sm" className="min-h-11 self-start md:min-h-8" onClick={addMember}>
                <Plus aria-hidden="true" />
                Agregar vocal
              </Button>
            </div>
            <p className="text-size-12-5 text-ink-faint">Cada persona integra el tribunal una sola vez. Solo el tribunal puede cargar las notas.</p>
          </>
        ) : (
          <TribunalReadOnly board={board} />
        )}
        <TribunalChangesHistory boardId={board.id} />
      </Card>

      <Card className="flex flex-col gap-3 p-4">
        <h3 className="font-heading text-size-16 font-semibold text-ink">Libro y folio</h3>
        {bookReason && <ReadOnlyNotice>{bookReason}</ReadOnlyNotice>}
        <div className="grid gap-4 md:grid-cols-2">
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="book-number">
              Libro <span className="font-normal text-ink-faint">(opcional)</span>
            </Label>
            <Input id="book-number" className={TOUCH_INPUT} maxLength={40} placeholder="Ej. 12" disabled={!bookEditable} value={draft.bookNumber} onChange={(event) => edit({ bookNumber: event.target.value })} />
          </div>
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="folio-number">
              Folio <span className="font-normal text-ink-faint">(opcional)</span>
            </Label>
            <Input id="folio-number" className={TOUCH_INPUT} maxLength={40} placeholder="Ej. 87" disabled={!bookEditable} value={draft.folioNumber} onChange={(event) => edit({ folioNumber: event.target.value })} />
          </div>
        </div>
        <p className="text-size-12-5 text-ink-faint">Salen en el acta descargada.</p>
      </Card>

      {saveError && (
        <Notice tone="danger" role="alert">
          {saveError} No se guardó nada nuevo.
        </Notice>
      )}
      {pendingChanges > 0 && (
        <StickyActionBar summary={`${pendingChanges} ${pendingChanges === 1 ? 'cambio sin guardar' : 'cambios sin guardar'}`} aria-label="Guardar los cambios de la mesa">
          <Button type="button" variant="outline" className="min-h-11" disabled={saving} onClick={discard}>
            Descartar
          </Button>
          <Button type="button" variant="primary" className="min-h-11" loading={saving} onClick={save}>
            Guardar cambios
          </Button>
        </StickyActionBar>
      )}
    </>
  );
}
