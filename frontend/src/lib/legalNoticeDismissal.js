const DISMISSED_KEY = 'legalNotice.dismissedBy';

export function isLegalNoticeDismissed(userId) {
  try {
    return sessionStorage.getItem(DISMISSED_KEY) === String(userId);
  } catch {
    return false;
  }
}

export function dismissLegalNotice(userId) {
  try {
    sessionStorage.setItem(DISMISSED_KEY, String(userId));
  } catch {
    return;
  }
}

export function clearLegalNoticeDismissal() {
  try {
    sessionStorage.removeItem(DISMISSED_KEY);
  } catch {
    return;
  }
}
