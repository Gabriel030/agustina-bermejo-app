import { buildFeedbackContext } from '@/lib/feedbackContext';

export function currentFeedbackContext() {
  return buildFeedbackContext({
    innerWidth: window.innerWidth,
    innerHeight: window.innerHeight,
    devicePixelRatio: window.devicePixelRatio,
    standalone: window.matchMedia('(display-mode: standalone)').matches || window.navigator.standalone === true,
    theme: document.documentElement.dataset.theme,
    online: window.navigator.onLine,
    userAgentData: window.navigator.userAgentData,
    userAgent: window.navigator.userAgent,
  });
}

export function currentAppVersion() {
  return [import.meta.env.VITE_BUILD_VERSION, import.meta.env.VITE_BUILD_SHA].filter(Boolean).join(' ');
}
