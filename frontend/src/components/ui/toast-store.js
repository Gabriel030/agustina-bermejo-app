import { useSyncExternalStore } from 'react';

const DEFAULT_DURATION = 4000;
const MAX_VISIBLE_TOASTS = 3;

let toastList = [];
let lastToastId = 0;
const listeners = new Set();

function publish(nextList) {
  toastList = nextList;
  listeners.forEach((listener) => listener());
}

function subscribeToToasts(listener) {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

function getToastList() {
  return toastList;
}

function createToast(type, message, options = {}) {
  lastToastId += 1;
  const id = options.id ?? lastToastId;
  const previous = toastList.find((existing) => existing.id === id);
  const item = {
    id,
    version: (previous?.version ?? 0) + 1,
    type,
    message,
    description: options.description,
    action: options.action,
    cancel: options.cancel,
    duration: options.duration ?? DEFAULT_DURATION,
  };
  publish([...toastList.filter((existing) => existing.id !== id), item].slice(-MAX_VISIBLE_TOASTS));
  return id;
}

export function dismissToast(id) {
  publish(toastList.filter((item) => item.id !== id));
}

export function useToastList() {
  return useSyncExternalStore(subscribeToToasts, getToastList);
}

export const toast = Object.assign((message, options) => createToast('message', message, options), {
  success: (message, options) => createToast('success', message, options),
  error: (message, options) => createToast('error', message, options),
  warning: (message, options) => createToast('warning', message, options),
  info: (message, options) => createToast('info', message, options),
  message: (message, options) => createToast('message', message, options),
  dismiss: (id) => {
    if (id === undefined) publish([]);
    else dismissToast(id);
  },
});
