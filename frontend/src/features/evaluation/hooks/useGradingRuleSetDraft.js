import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { describeError } from '@/api/describeError';
import { toast } from '@/components/ui/toast-store';
import { useUnsavedChangesGuard } from '@/features/evaluation/hooks/useUnsavedChangesGuard';
import { gradingRuleSetsPathOf } from '@/features/evaluation/lib/gradingRuleSetPaths';
import { useSaveGradingRuleSetDraft, usePublishGradingRuleSet } from '@/features/evaluation/hooks/useGradingRuleSets';
import {
  changeCountOf,
  comparisonRowsOf,
  formFromDetail,
  payloadOf,
  publishedRulesOf,
  saveDraftRequestOf,
  validateGradingRuleSet,
} from '@/features/evaluation/lib/gradingRuleSetForm';

const REVISION_MISMATCH_CODE = 'GRADING_RULE_SET_REVISION_MISMATCH';
const DRAFT_SAVED_MESSAGE = 'Borrador guardado.';

function focusField(fieldId) {
  document.getElementById(fieldId)?.focus();
}

export function useGradingRuleSetDraft({ detail, reloadDetail }) {
  const navigate = useNavigate();
  const listPath = gradingRuleSetsPathOf(useLocation().pathname);
  const saveMutation = useSaveGradingRuleSetDraft();
  const publishMutation = usePublishGradingRuleSet();
  const [baselineForm] = useState(() => formFromDetail(detail));
  const [form, setForm] = useState(baselineForm);
  const [savedPayload, setSavedPayload] = useState(() => payloadOf(baselineForm));
  const [revision, setRevision] = useState(detail.revision);
  const [hasDraft, setHasDraft] = useState(Boolean(detail.draftVersion));
  const [attempted, setAttempted] = useState(false);
  const [conflict, setConflict] = useState(false);
  const [failureMessage, setFailureMessage] = useState(null);
  const [reviewOpen, setReviewOpen] = useState(false);
  const [discardOpen, setDiscardOpen] = useState(false);

  const publishedRules = publishedRulesOf(detail);
  const errors = validateGradingRuleSet(form);
  const rows = comparisonRowsOf({ publishedName: detail.name, form, publishedRules });
  const changeCount = changeCountOf(rows);
  const dirty = payloadOf(form) !== savedPayload;
  const busy = saveMutation.isPending || publishMutation.isPending;
  const blocked = errors.length > 0;
  const canReview = changeCount > 0 && !blocked && !busy;
  const canSaveDraft = hasDraft && dirty && !blocked && !busy;
  useUnsavedChangesGuard(dirty);

  function updateName(name) {
    setForm((current) => ({ ...current, name }));
  }

  function updateRules(transform) {
    setForm((current) => ({ ...current, rules: transform(current.rules) }));
  }

  function acceptRevision(saved) {
    setRevision(saved.revision);
    setHasDraft(true);
    setConflict(false);
    setFailureMessage(null);
  }

  async function persistDraft() {
    const saved = await saveMutation.mutateAsync({ ruleSetId: detail.id, body: saveDraftRequestOf(form, revision) });
    acceptRevision(saved);
    setSavedPayload(payloadOf(form));
    return saved;
  }

  function handleFailure(error) {
    if (error?.code === REVISION_MISMATCH_CODE) {
      setConflict(true);
      return;
    }
    setFailureMessage(describeError(error).message);
  }

  function focusFirstError() {
    setAttempted(true);
    if (errors.length > 0) focusField(errors[0].fieldId);
  }

  async function saveDraft() {
    if (blocked) return focusFirstError();
    try {
      await persistDraft();
      toast.success(DRAFT_SAVED_MESSAGE);
    } catch (error) {
      handleFailure(error);
    }
    return undefined;
  }

  async function publish() {
    if (blocked) return focusFirstError();
    if (changeCount === 0) return undefined;
    try {
      if (!hasDraft || dirty) await persistDraft();
      const published = await publishMutation.mutateAsync(detail.id);
      setReviewOpen(false);
      toast.success(`Versión ${published.publishedVersion.number} publicada. Rige desde el próximo ciclo.`);
      navigate(listPath);
    } catch (error) {
      setReviewOpen(false);
      handleFailure(error);
    }
    return undefined;
  }

  async function keepChangesAfterReload() {
    const { data } = await reloadDetail();
    setRevision(data.revision);
    setHasDraft(Boolean(data.draftVersion));
    setConflict(false);
  }

  async function showTheirVersion() {
    const { data } = await reloadDetail();
    const fresh = formFromDetail(data);
    setForm(fresh);
    setSavedPayload(payloadOf(fresh));
    setRevision(data.revision);
    setHasDraft(Boolean(data.draftVersion));
    setAttempted(false);
    setConflict(false);
    toast.info('Cargamos la versión guardada por otra persona. Tus cambios anteriores no se guardaron.');
  }

  function leaveEditor() {
    setDiscardOpen(false);
    navigate(listPath);
  }

  function openPracticeWithExamples() {
    navigate(`${listPath}/probar`);
  }

  return {
    form,
    rules: form.rules,
    publishedRules,
    rows,
    changeCount,
    errors: attempted ? errors : [],
    errorCount: errors.length,
    blocked,
    attempted,
    hasDraft,
    dirty,
    busy,
    saving: saveMutation.isPending,
    publishing: publishMutation.isPending,
    canReview,
    canSaveDraft,
    conflict,
    failureMessage,
    reviewOpen,
    discardOpen,
    setReviewOpen,
    setDiscardOpen,
    updateName,
    updateRules,
    saveDraft,
    publish,
    focusFirstError,
    keepChangesAfterReload,
    showTheirVersion,
    leaveEditor,
    openPracticeWithExamples,
    versionNumber: detail.draftVersion?.number ?? (detail.publishedVersion?.number ?? 0) + 1,
  };
}
