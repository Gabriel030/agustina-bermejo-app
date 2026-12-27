import { useCallback, useState } from 'react';

const MINIMIZED_STORAGE_KEY = 'feedbackTab:minimized';

function readMinimized() {
  try {
    return window.localStorage.getItem(MINIMIZED_STORAGE_KEY) === 'true';
  } catch {
    return false;
  }
}

function writeMinimized(minimized) {
  try {
    window.localStorage.setItem(MINIMIZED_STORAGE_KEY, String(minimized));
  } catch {
    return;
  }
}

export function useFeedbackTabPreference() {
  const [minimized, setMinimized] = useState(readMinimized);

  const changeMinimized = useCallback((next) => {
    writeMinimized(next);
    setMinimized(next);
  }, []);

  return {
    minimized,
    minimize: () => changeMinimized(true),
    restore: () => changeMinimized(false),
  };
}
