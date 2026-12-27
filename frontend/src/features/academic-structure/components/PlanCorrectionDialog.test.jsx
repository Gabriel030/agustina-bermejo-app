import { describe, expect, it, vi } from 'vitest';
import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { server } from '@/test/mocks/server';
import { errorBody } from '@/test/fixtures/errors';
import { renderWithProviders } from '@/test/renderWithProviders';
import { PlanCorrectionDialog } from './PlanCorrectionDialog';

vi.mock('@/components/ui/toast-store', () => ({ toast: { success: vi.fn(), error: vi.fn() } }));
vi.setConfig({ testTimeout: 20000 });

const API = 'http://localhost:8080';
const REASON = 'La correlativa se cargó por error';

function group(count) {
  const all = Array.from({ length: count }, (_, index) => ({ programEnrollmentId: 100 + index, programCohortId: 7 + (index % 3), subjects: [] }));
  return { count, sample: all.slice(0, 5), all };
}

function previewOf({ hardens, canNowEnroll = 0, nowFailing = 0, graduationBroken = 0 }) {
  return {
    type: 'REMOVE_PREREQUISITE', hardens, fingerprint: 'fp-1', unchanged: 9,
    canNowEnroll: group(canNowEnroll), nowFailing: group(nowFailing), graduationBroken: group(graduationBroken),
  };
}

const CONFIRMED = {
  id: 1, planId: 3, type: 'REMOVE_PREREQUISITE', hardens: false, canNowEnrollCount: 3, nowFailingCount: 0, graduationBrokenCount: 0,
  newFingerprint: 'fp-2', createdAt: '2026-12-26T10:00:00Z',
};

function mount({ preview, onConfirm, onClose = vi.fn() }) {
  server.use(
    http.post(`${API}/curriculum-plans/3/corrections/preview`, () => HttpResponse.json(preview)),
    http.post(`${API}/curriculum-plans/3/corrections`, onConfirm ?? (() => HttpResponse.json(CONFIRMED))),
  );
  renderWithProviders(
    <PlanCorrectionDialog open onClose={onClose} planId={3} correction={{ type: 'REMOVE_PREREQUISITE', targetId: 55 }} title="Quitar la correlativa «Álgebra I»" context="Análisis Matemático · Plan 2024." />,
  );
  return onClose;
}

async function reviewImpact(user) {
  await user.type(await screen.findByLabelText('Motivo (obligatorio)'), REASON);
  await user.click(screen.getByRole('button', { name: 'Revisar impacto' }));
}

describe('PlanCorrectionDialog', () => {
  it('givenShortReason_whenOpened_thenReviewImpactIsDisabled', async () => {
    mount({ preview: previewOf({ hardens: false }) });
    const user = userEvent.setup();

    await user.type(await screen.findByLabelText('Motivo (obligatorio)'), 'corto');

    expect(screen.getByRole('button', { name: 'Revisar impacto' })).toBeDisabled();
  });

  it('givenLoosening_whenReviewingImpact_thenShowsCountsAndNoRedWarning', async () => {
    mount({ preview: previewOf({ hardens: false, canNowEnroll: 12 }) });
    const user = userEvent.setup();

    await reviewImpact(user);

    expect(await screen.findByText('Pasan a poder anotarse')).toBeInTheDocument();
    expect(screen.getByText('12', { selector: 'dd' })).toBeInTheDocument();
    expect(screen.getByText(/Esta corrección afloja el plan/)).toBeInTheDocument();
    expect(screen.queryByText(/pasan a incumplir \(/)).not.toBeInTheDocument();
    expect(screen.getByText(/Se avisará a 12 alumnos y a los Preceptores de 3 cohortes afectadas/)).toBeInTheDocument();
  });

  it('givenHardeningWithFailures_whenReviewingImpact_thenShowsRedWarning', async () => {
    mount({ preview: previewOf({ hardens: true, nowFailing: 9, graduationBroken: 2 }) });
    const user = userEvent.setup();

    await reviewImpact(user);

    expect(await screen.findByText('9 alumnos pasan a incumplir (2 con egreso pendiente roto).')).toBeInTheDocument();
    expect(screen.getByText(/Esta corrección endurece el plan/)).toBeInTheDocument();
  });

  it('givenPreview_whenConfirming_thenSendsFingerprintAndReasonAndCloses', async () => {
    const sent = [];
    const onConfirm = vi.fn(async ({ request }) => {
      sent.push(await request.json());
      return HttpResponse.json(CONFIRMED);
    });
    const onClose = mount({ preview: previewOf({ hardens: false, canNowEnroll: 3 }), onConfirm });
    const user = userEvent.setup();

    await reviewImpact(user);
    await user.click(await screen.findByRole('button', { name: 'Confirmar y avisar' }));

    await waitFor(() => expect(onClose).toHaveBeenCalled());
    expect(sent[0]).toEqual({ type: 'REMOVE_PREREQUISITE', targetId: 55, reason: REASON, fingerprint: 'fp-1' });
  });

  it('givenStaleFingerprint_whenConfirming_thenBlocksConfirmAndGoingBackAllowsReview', async () => {
    const onConfirm = () => HttpResponse.json(errorBody('PLAN_CORRECTION_STALE_PREVIEW'), { status: 409 });
    mount({ preview: previewOf({ hardens: false, canNowEnroll: 3 }), onConfirm });
    const user = userEvent.setup();

    await reviewImpact(user);
    await user.click(await screen.findByRole('button', { name: 'Confirmar y avisar' }));

    expect(await screen.findByText('El plan cambió mientras lo revisabas.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Confirmar y avisar' })).toBeDisabled();

    await user.click(screen.getByRole('button', { name: 'Volver' }));

    expect(await screen.findByLabelText('Motivo (obligatorio)')).toHaveValue(REASON);
    expect(screen.getByRole('button', { name: 'Revisar impacto' })).toBeEnabled();
  });

  it('givenOpenTransferBatch_whenConfirming_thenShowsMessageAndKeepsConfirmEnabled', async () => {
    const onConfirm = () => HttpResponse.json(errorBody('PLAN_HAS_OPEN_TRANSFER_BATCH'), { status: 409 });
    mount({ preview: previewOf({ hardens: false, canNowEnroll: 3 }), onConfirm });
    const user = userEvent.setup();

    await reviewImpact(user);
    await user.click(await screen.findByRole('button', { name: 'Confirmar y avisar' }));

    expect(await screen.findByText(/lote de pase en firma/)).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Confirmar y avisar' })).toBeEnabled();
  });
});
