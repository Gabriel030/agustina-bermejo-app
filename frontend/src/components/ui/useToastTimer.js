import { useEffect, useRef } from 'react';

export function useToastTimer({ duration, paused, onExpire }) {
  const remainingRef = useRef(duration);
  const runningSinceRef = useRef(null);

  useEffect(() => {
    if (!Number.isFinite(duration)) return undefined;

    if (paused) {
      if (runningSinceRef.current !== null) {
        remainingRef.current = Math.max(0, remainingRef.current - (Date.now() - runningSinceRef.current));
        runningSinceRef.current = null;
      }
      return undefined;
    }

    runningSinceRef.current = Date.now();
    const timer = setTimeout(onExpire, remainingRef.current);
    return () => clearTimeout(timer);
  }, [duration, paused, onExpire]);
}
