import { useState } from 'react';
import { describeError } from '@/api/describeError';
import { toast } from '@/components/ui/toast-store';
import {
  useCreateSyllabusDraftFromCurrent,
  usePublishSyllabusDraft,
  useSaveSyllabusDraft,
  useSyllabusVersion,
  useSyllabusView,
} from './useSyllabus';

export function useSyllabusProgram(owner, canManage) {
  const view = useSyllabusView(owner);
  const [selectedVersionNumber, setSelectedVersionNumber] = useState(null);
  const versionQuery = useSyllabusVersion(owner, selectedVersionNumber);
  const saveDraft = useSaveSyllabusDraft(owner);
  const createDraft = useCreateSyllabusDraftFromCurrent(owner);
  const publish = usePublishSyllabusDraft(owner);

  const syllabus = view.data ?? null;
  const isViewingVersion = selectedVersionNumber !== null;
  const shownVersion = isViewingVersion ? (versionQuery.data ?? null) : (syllabus?.draft ?? syllabus?.current ?? null);
  const isAssociated = syllabus?.relation === 'ASSOCIATED';
  const hasDraft = Boolean(syllabus?.draft);
  const hasCurrent = Boolean(syllabus?.current);

  async function saveValues(values) {
    try {
      await saveDraft.mutateAsync(values);
      toast.success('Borrador guardado');
      return true;
    } catch (error) {
      toast.error(describeError(error).message);
      return false;
    }
  }

  async function startDraftFromCurrent() {
    try {
      await createDraft.mutateAsync();
      toast.success('Borrador creado a partir de la versión vigente');
    } catch (error) {
      toast.error(describeError(error).message);
    }
  }

  async function publishDraft() {
    try {
      const published = await publish.mutateAsync();
      toast.success(`Versión ${published.number} publicada`);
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
    sourceKey: `${selectedVersionNumber ?? 'current'}-${shownVersion?.id ?? 'none'}-${shownVersion?.number ?? 'none'}`,
    selectedVersionNumber,
    isViewingVersion,
    isAssociated,
    hasDraft,
    hasCurrent,
    isEditable: canManage && !isAssociated && !isViewingVersion && (hasDraft || !hasCurrent),
    canStartDraft: canManage && !isAssociated && !isViewingVersion && !hasDraft && hasCurrent,
    isSaving: saveDraft.isPending,
    isStartingDraft: createDraft.isPending,
    isPublishing: publish.isPending,
    selectVersion: setSelectedVersionNumber,
    showCurrentWork: () => setSelectedVersionNumber(null),
    saveValues,
    startDraftFromCurrent,
    publishDraft,
  };
}
