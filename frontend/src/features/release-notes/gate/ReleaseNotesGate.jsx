import { useMemo, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useActiveRole } from '@/hooks/useActiveRole';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { usePrimerosPasos } from '@/features/onboarding';
import { ReleaseNotesModal } from '@/features/release-notes/gate/ReleaseNotesModal';
import { buildDigest } from '@/features/release-notes/gate/releaseNotesDigest';
import { useReleaseNotes } from '@/features/release-notes/hooks/useReleaseNotes';
import { canSeeReleaseNotes } from '@/features/release-notes/lib/releaseNotesAccess';

const SHOWN_FLAG = 'release-notes.gate.shown';
const NOTES_PATH = '/novedades';
const MAIN_CONTENT_ID = 'main-content';

function isTypingInAField() {
  const active = document.activeElement;
  if (!active) return false;
  return active.isContentEditable || ['INPUT', 'TEXTAREA', 'SELECT'].includes(active.tagName);
}

function focusMainContent(event) {
  event.preventDefault();
  document.getElementById(MAIN_CONTENT_ID)?.focus();
}

export function ReleaseNotesGate() {
  const { roleBase, activeRole } = useActiveRole();
  const canSee = canSeeReleaseNotes(roleBase);
  const { unseen, isLoaded, markSeen } = useReleaseNotes({ enabled: canSee });
  const primerosPasos = usePrimerosPasos();
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const compact = useMediaQuery('(max-width: 767px)');
  const [landingPath] = useState(pathname);
  const flagKey = `${SHOWN_FLAG}.${activeRole}`;
  const [dismissedKeys, setDismissedKeys] = useState([]);
  const [shown, setShown] = useState(false);
  const digest = useMemo(() => buildDigest(unseen), [unseen]);

  const closed = dismissedKeys.includes(flagKey) || sessionStorage.getItem(flagKey) === '1';
  const atLanding = pathname === landingPath && pathname !== NOTES_PATH;
  const eligible = canSee && isLoaded && digest !== null && !closed && atLanding && !primerosPasos?.isOpen;
  if (eligible && !shown && !isTypingInAField()) setShown(true);
  const open = eligible && shown;
  if (!open) return null;

  const dismiss = () => {
    sessionStorage.setItem(flagKey, '1');
    setDismissedKeys((keys) => [...keys, flagKey]);
    Promise.resolve(markSeen(digest.latestRelease)).catch(() => undefined);
  };
  const seeAll = () => {
    dismiss();
    navigate(NOTES_PATH);
  };

  return <ReleaseNotesModal digest={digest} compact={compact} onDismiss={dismiss} onSeeAll={seeAll} onCloseAutoFocus={focusMainContent} />;
}
