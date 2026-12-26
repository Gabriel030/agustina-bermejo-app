import { useState } from 'react';
import { useUpdatePrerequisiteRequirements } from '@/features/academic-structure/hooks/usePrograms';
import {
  REQUIREMENT_MOMENTS,
  PROMOTION_BELOW_COURSE_MESSAGE,
  momentValues,
  promotionBelowCourse,
} from '@/features/academic-structure/lib/prerequisiteLabels';

function changedFields(prerequisite, draft) {
  const saved = momentValues(prerequisite);
  return REQUIREMENT_MOMENTS.filter(({ field }) => draft[field] !== saved[field]);
}

export function usePrerequisiteMomentDrafts(prerequisites) {
  const [drafts, setDrafts] = useState({});
  const [saved, setSaved] = useState([]);
  const [failures, setFailures] = useState([]);
  const [saving, setSaving] = useState(false);
  const update = useUpdatePrerequisiteRequirements();

  function valuesFor(prerequisite) {
    return drafts[prerequisite.id] ?? momentValues(prerequisite);
  }

  function setMoment(prerequisite, field, value) {
    setSaved([]);
    setFailures([]);
    setDrafts((current) => ({ ...current, [prerequisite.id]: { ...valuesFor(prerequisite), [field]: value } }));
  }

  const changes = (prerequisites ?? [])
    .map((prerequisite) => ({
      prerequisite,
      draft: valuesFor(prerequisite),
      fields: changedFields(prerequisite, valuesFor(prerequisite)),
    }))
    .filter((change) => change.fields.length > 0);
  const incoherent = changes.some((change) => promotionBelowCourse(change.draft));

  function discard() {
    setDrafts({});
    setFailures([]);
  }

  async function save() {
    setSaving(true);
    setSaved([]);
    setFailures([]);
    const succeededIds = [];
    const succeededNames = [];
    const failed = [];
    for (const { prerequisite, draft } of changes) {
      try {
        await update.mutateAsync({ id: prerequisite.id, ...draft });
        succeededIds.push(prerequisite.id);
        succeededNames.push(prerequisite.prerequisiteSubjectName);
      } catch (error) {
        failed.push({
          id: prerequisite.id,
          name: prerequisite.prerequisiteSubjectName,
          message: error?.code === 'INVALID_PREREQUISITE' ? PROMOTION_BELOW_COURSE_MESSAGE : 'No se cambió nada. Probá de nuevo.',
        });
      }
    }
    setDrafts((current) => Object.fromEntries(Object.entries(current).filter(([id]) => !succeededIds.includes(Number(id)))));
    setSaved(succeededNames);
    setFailures(failed);
    setSaving(false);
  }

  return { valuesFor, setMoment, changes, incoherent, saving, saved, failures, discard, save };
}
