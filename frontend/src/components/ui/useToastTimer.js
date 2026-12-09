import { useEffect, useRef } from 'react';

export function useToastTimer({ duration, version, paused, onExpire }) {
  const remainingRef = useRef(duration);
  const runningSinceRef = useRef(null);
  const versionRef = useRef(version);

  useEffect(() => {
    if (versionRef.current !== version) {
      versionRef.current = version;
      remainingRef.current = duration;
      runningSinceRef.current = null;
    }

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
  }, [duration, version, paused, onExpire]);
}
