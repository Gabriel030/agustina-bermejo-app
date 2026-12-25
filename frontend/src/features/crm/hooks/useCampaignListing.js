import { useMemo, useState } from 'react';
import { useQueries } from '@tanstack/react-query';
import { useSearchParams } from 'react-router-dom';
import { useProgramas } from '@/hooks/useCatalogo';
import { programCohortsQueryOptions } from '@/features/academic-structure';
import { useCampaigns, useDiscountCatalog } from '@/features/crm/hooks/useCampaigns';
import { CAMPAIGN_PAGE_SIZE, CAMPAIGN_SEGMENT_PARAM, DEFAULT_CAMPAIGN_SEGMENT, segmentOf } from '@/features/crm/lib/campaign';

function namesById(items, labelOf) {
  return new Map((items ?? []).map((item) => [item.id, labelOf(item)]));
}

function distinctProgramIds(campaigns) {
  return [...new Set(campaigns.map((campaign) => campaign.programId))];
}

export function useCampaignListing() {
  const [searchParams, setSearchParams] = useSearchParams();
  const [page, setPage] = useState(1);
  const segment = segmentOf(searchParams.get(CAMPAIGN_SEGMENT_PARAM) ?? DEFAULT_CAMPAIGN_SEGMENT);
  const campaigns = useCampaigns({ statuses: segment.statuses, page: page - 1, size: CAMPAIGN_PAGE_SIZE });
  const programs = useProgramas();
  const definitions = useDiscountCatalog();
  const cohortQueries = useQueries({
    queries: distinctProgramIds(campaigns.data?.items ?? []).map((programId) => programCohortsQueryOptions(programId)),
  });
  const cohortLabels = useMemo(
    () => namesById(cohortQueries.flatMap((query) => query.data ?? []), (cohort) => cohort.label),
    [cohortQueries],
  );
  const programNames = useMemo(() => namesById(programs.data, (program) => program.name), [programs.data]);
  const definitionNames = useMemo(() => namesById(definitions.data, (definition) => definition.name), [definitions.data]);

  function changeSegment(key) {
    setPage(1);
    setSearchParams(
      (previous) => {
        const next = new URLSearchParams(previous);
        if (key === DEFAULT_CAMPAIGN_SEGMENT) next.delete(CAMPAIGN_SEGMENT_PARAM);
        else next.set(CAMPAIGN_SEGMENT_PARAM, key);
        return next;
      },
      { replace: true },
    );
  }

  return { segment, campaigns, page, setPage, changeSegment, programNames, definitionNames, cohortLabels };
}
