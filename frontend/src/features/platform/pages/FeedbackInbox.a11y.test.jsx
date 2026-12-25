import { describe, expect, it } from 'vitest';
import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { server } from '@/test/mocks/server';
import { axe } from '@/test/axe';
import { renderWithProviders } from '@/test/renderWithProviders';
import { platformFeedbackCounts, platformFeedbackDetail, platformFeedbackItem, platformFeedbackNote, platformFeedbackPage } from '@/test/fixtures/platformFeedback';
import { platformFeedbackDetailHandler, platformFeedbackListHandler } from '@/test/mocks/platformFeedbackHandlers';
import { FeedbackInbox } from './FeedbackInbox';

describe('FeedbackInbox accessibility', () => {
  it('listHasNoAxeViolationsAndAnnouncesResults', async () => {
    server.use(platformFeedbackListHandler(platformFeedbackPage([platformFeedbackItem()], { counts: platformFeedbackCounts({ NEW: 1 }) })));
    const { container } = renderWithProviders(<FeedbackInbox />, { route: '/platform_admin/feedback' });

    await screen.findByText('No puedo cargar la nota');

    expect(await axe(container)).toHaveNoViolations();
    expect(screen.getByRole('status')).toHaveTextContent('Mostrando 1–1 de 1');
  });

  it('detailHasNoAxeViolationsAndKeepsFocusInsideTheDialog', async () => {
    server.use(
      platformFeedbackListHandler(platformFeedbackPage([platformFeedbackItem()], { counts: platformFeedbackCounts({ NEW: 1 }) })),
      platformFeedbackDetailHandler(platformFeedbackDetail({ notes: [platformFeedbackNote()] })),
    );
    const user = userEvent.setup();
    renderWithProviders(<FeedbackInbox />, { route: '/platform_admin/feedback' });

    await user.click(await screen.findByText('No puedo cargar la nota'));
    const detail = await screen.findByRole('dialog', { name: 'No puedo cargar la nota' });
    await within(detail).findByText('Marcela Quiroga');

    expect(await axe(detail)).toHaveNoViolations();
    await user.tab();
    expect(detail).toContainElement(document.activeElement);
  });
});
