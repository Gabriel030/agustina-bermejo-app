import { DescriptionList } from '@/components/DescriptionList';
import { StatusPill } from '@/components/StatusPill';
import { REGIME_LABELS, regimeOf } from '@/features/academic-structure/lib/subjectBank';

function minimumsOf(scheme) {
  const minimums = [scheme.minRegularGrade, scheme.minApprovalGrade].filter((grade) => grade != null);
  return minimums.length ? minimums.join(' / ') : '—';
}

export function SchemeDetailList({ scheme }) {
  return (
    <DescriptionList
      labelWidth="8rem"
      items={[
        { label: 'Parciales', value: scheme.examCountExpected },
        { label: 'TPs', value: scheme.tpCountExpected },
        { label: 'Régimen', value: REGIME_LABELS[regimeOf(scheme)] },
        { label: 'Mínimos', value: minimumsOf(scheme) },
        { label: 'Recuperatorios', value: scheme.recoveryQuota },
        {
          label: 'Estado',
          value: <StatusPill tone={scheme.inUse ? 'accent' : 'neutral'}>{scheme.inUse ? 'En uso' : 'Sin uso'}</StatusPill>,
        },
      ]}
    />
  );
}
