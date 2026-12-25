import { useId, useState } from 'react';
import { Button } from '@/components/ui/button';
import { Textarea } from '@/components/ui/textarea';
import { FieldError } from '@/components/FieldError';
import { describeError } from '@/api/describeError';
import { useAddPlatformFeedbackNote } from '@/features/platform/hooks/useAddPlatformFeedbackNote';
import { formatFeedbackMoment } from '@/features/platform/lib/feedbackInbox';

export const FEEDBACK_NOTE_MAX = 1000;

export function FeedbackNotes({ feedbackId, notes }) {
  const [body, setBody] = useState('');
  const addNote = useAddPlatformFeedbackNote(feedbackId);
  const fieldId = useId();
  const errorId = useId();
  const trimmed = body.trim();

  const submit = () => addNote.mutate(trimmed, { onSuccess: () => setBody('') });

  return (
    <section aria-labelledby={`${fieldId}-title`} className="flex flex-col gap-2">
      <h3 id={`${fieldId}-title`} className="text-size-14 font-semibold">Notas internas</h3>
      {notes.length > 0 && (
        <ul className="flex flex-col gap-2">
          {notes.map((note) => (
            <li key={note.id} className="rounded-control border border-border bg-neutral-bg px-2.5 py-2 text-size-13">
              <p className="whitespace-pre-wrap [overflow-wrap:anywhere]">{note.body}</p>
              <p className="mt-1 text-size-12 text-ink-faint">
                {note.authorName} · <span className="tabular-nums">{formatFeedbackMoment(note.createdAt)}</span>
              </p>
            </li>
          ))}
        </ul>
      )}
      <label htmlFor={fieldId} className="text-size-13 text-ink-soft">Nueva nota (no la ve el instituto)</label>
      <Textarea
        id={fieldId}
        rows={2}
        maxLength={FEEDBACK_NOTE_MAX}
        value={body}
        aria-invalid={addNote.isError || undefined}
        aria-describedby={addNote.isError ? errorId : undefined}
        onChange={(event) => setBody(event.target.value)}
      />
      <FieldError id={errorId}>{addNote.isError ? describeError(addNote.error).message : null}</FieldError>
      <Button type="button" variant="outline" className="min-h-11 self-end md:min-h-8" loading={addNote.isPending} disabled={!trimmed || addNote.isPending} onClick={submit}>
        Agregar nota
      </Button>
    </section>
  );
}
