import { useState } from 'react';

export function useFichaDraft(base) {
  const [editing, setEditing] = useState(false);
  const [overrides, setOverrides] = useState({});
  const [step, setStep] = useState(null);

  return {
    editing,
    step,
    setStep,
    draft: { ...base, ...overrides },
    change: (key, value) => setOverrides((current) => ({ ...current, [key]: value })),
    discard: () => setOverrides({}),
    start: () => {
      setOverrides({});
      setEditing(true);
    },
    stop: () => {
      setOverrides({});
      setStep(null);
      setEditing(false);
    },
    forget: (keys) =>
      setOverrides((current) => Object.fromEntries(Object.entries(current).filter(([key]) => !keys.includes(key)))),
  };
}
