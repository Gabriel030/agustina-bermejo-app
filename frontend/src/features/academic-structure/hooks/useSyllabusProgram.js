import { useState } from 'react';
import { describeError } from '@/api/describeError';
import { toast } from '@/components/ui/toast-store';
import { syllabusSharingLabel } from '@/features/academic-structure/lib/syllabus';
import {
  useCreateSyllabusDraftFromCurrent,
  useDiscardSyllabusDraft,
  usePublishSyllabusDraft,
  useSaveSyllabusDraft,
  useSyllabusVersion,
  useSyllabusView,
} from './useSyllabus';

function publishedMessage({ number, sharedCount, hadCurrent, kind }) {
  const sharing = hadCurrent && sharedCount > 0 ? ` Ya la ven ${syllabusSharingLabel(kind, sharedCount)}.` : '';
  return `Se publicó la versión ${number}.${sharing}`;
}

export function useSyllabusProgram(owner, canManage) {
  const view = useSyllabusView(owner);
  const [selectedVersionNumber, setSelectedVersionNumber] = useState(null);
  const [isStartingBlank, setIsStartingBlank] = useState(false);
  const versionQuery = useSyllabusVersion(owner, selectedVersionNumber);
  const saveDraft = useSaveSyllabusDraft(owner);
  const createDraft = useCreateSyllabusDraftFromCurrent(owner);
  const publish = usePublishSyllabusDraft(owner);
  const discard = useDiscardSyllabusDraft(owner);

  const syllabus = view.data ?? null;
  const isViewingVersion = selectedVersionNumber !== null;
  const isAssociated = syllabus?.relation === 'ASSOCIATED';
  const hasDraft = Boolean(syllabus?.draft);
  const hasCurrent = Boolean(syllabus?.current);
  const canEdit = canManage && !isAssociated && !isViewingVersion;
  const shownVersion = isViewingVersion ? (versionQuery.data ?? null) : (syllabus?.draft ?? syllabus?.current ?? null);

  async function saveValues(values) {
    try {
      await saveDraft.mutateAsync(values);
      setIsStartingBlank(false);
      toast.success('Borrador guardado.');
      return true;
    } catch (error) {
      toast.error(describeError(error).message);
      return false;
    }
  }

  async function startDraftFromCurrent() {
    try {
      await createDraft.mutateAsync();
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  async function discardDraft() {
    if (!hasDraft) {
      setIsStartingBlank(false);
      return true;
    }
    try {
      await discard.mutateAsync();
      setIsStartingBlank(false);
      setSelectedVersionNumber(null);
      return true;
    } catch (error) {
      toast.error(describeError(error).message);
      return false;
    }
  }

  async function publishDraft() {
    const message = { kind: owner.kind, sharedCount: syllabus?.sharedByCount ?? 0, hadCurrent: hasCurrent };
    try {
      const published = await publish.mutateAsync();
      toast.success(publishedMessage({ ...message, number: published.number }));
      return true;
    } catch (error) {
      toast.error(describeError(error).message);
      return false;
    }
  }

  return {
    view,
    syllabus,
    shownVersion,
    sourceKey: `${selectedVersionNumber ?? 'current'}-${isAssociated}`,
    shownVersionId: shownVersion?.id ?? null,
    versionView: versionQuery,
    selectedVersionNumber,
    isViewingVersion,
    isAssociated,
    hasDraft,
    hasCurrent,
    isEmpty: syllabus !== null && !isAssociated && !hasCurrent && !hasDraft,
    isStartingBlank,
    isEditing: canEdit && (hasDraft || isStartingBlank),
    canStartDraft: canEdit && !hasDraft && hasCurrent,
    draftNumber: syllabus?.draft?.number ?? (hasCurrent ? syllabus.current.number + 1 : 1),
    sharedCount: syllabus?.sharedByCount ?? 0,
    isSaving: saveDraft.isPending,
    isStartingDraft: createDraft.isPending,
    isPublishing: publish.isPending,
    isDiscarding: discard.isPending,
    selectVersion: setSelectedVersionNumber,
    startBlankProgram: () => setIsStartingBlank(true),
    saveValues,
    startDraftFromCurrent,
    publishDraft,
    discardDraft,
  };
}
