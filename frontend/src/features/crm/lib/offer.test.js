import { describe, expect, it } from 'vitest';
import {
  buildOfferFacetParams,
  buildOfferListParams,
  offerTerms,
  offerTimeline,
  segmentCounts,
  segmentOf,
} from '@/features/crm/lib/offer';

const emptyGrid = { search: '', page: 1, sorting: [], columnFilters: [] };

describe('offer lib', () => {
  it('sendsThePendingSegmentStatusesAndNewestFirstByDefault', () => {
    const params = buildOfferListParams(emptyGrid, segmentOf('pending'), 10);

    expect(params.statuses).toEqual(['REQUESTED']);
    expect(params.sort).toBe('requestedAt,desc');
    expect(params.page).toBe(0);
    expect(params.size).toBe(10);
  });

  it('prefersTheStatusColumnFilterOverTheSegment', () => {
    const grid = { ...emptyGrid, columnFilters: [{ id: 'status', value: ['GRANT_FAILED'] }] };

    expect(buildOfferListParams(grid, segmentOf('pending'), 10).statuses).toEqual(['GRANT_FAILED']);
  });

  it('mapsCostRangeAndRequesterFiltersToServerParams', () => {
    const grid = {
      ...emptyGrid,
      search: ' Lucía ',
      columnFilters: [
        { id: 'cost', value: { from: '1000', to: '' } },
        { id: 'requestedBy', value: ['7'] },
      ],
    };

    const params = buildOfferListParams(grid, segmentOf('all'), 10);

    expect(params.q).toBe('Lucía');
    expect(params.costFrom).toBe('1000');
    expect(params.costTo).toBeUndefined();
    expect(params.requestedByPersonIds).toEqual(['7']);
    expect(params.statuses).toBeNull();
  });

  it('leavesStatusesOutOfTheFacetQueryToCountEverySegment', () => {
    const grid = { ...emptyGrid, columnFilters: [{ id: 'status', value: ['GRANTED'] }] };

    expect(buildOfferFacetParams(grid).statuses).toBeUndefined();
  });

  it('addsUpFacetCountsPerSegment', () => {
    const data = {
      total: 9,
      status: [
        { value: 'REQUESTED', count: 3 },
        { value: 'APPROVED', count: 2 },
        { value: 'GRANT_FAILED', count: 1 },
        { value: 'GRANTED', count: 1 },
        { value: 'REJECTED', count: 2 },
      ],
    };

    expect(segmentCounts(data)).toEqual({ all: 9, pending: 3, approved: 3, granted: 1, closed: 2 });
  });

  it('describesTermsWithPercentAndInstallments', () => {
    expect(offerTerms({ termsPercent: 40, coveredInstallments: 12 })).toBe('40 % · 12 cuotas');
    expect(offerTerms({ termsPercent: null, coveredInstallments: 1 })).toBe('1 cuota');
  });

  it('buildsTheTimelineFromRequestDecisionAndExpiry', () => {
    const offer = {
      status: 'APPROVED',
      requestedByName: 'Marcos',
      requestedAt: '2026-12-10T10:00:00',
      decidedByName: 'Laura',
      decidedAt: '2026-12-15T10:00:00',
      expiresAt: '2027-01-14T10:00:00',
    };

    expect(offerTimeline(offer).map((step) => step.key)).toEqual(['requested', 'decided', 'expires']);
    expect(offerTimeline({ ...offer, status: 'REJECTED' })[1].title).toBe('Rechazó Laura');
  });
});
