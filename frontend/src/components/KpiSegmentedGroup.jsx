import { useSlidingIndicator } from '@/hooks/useSlidingIndicator';
import { cn } from '@/lib/utils';

export function KpiSegmentedGroup({ label, children, className }) {
  const { containerRef, rect } = useSlidingIndicator('[data-state="on"]');
  return (
    <div
      ref={containerRef}
      role="group"
      aria-label={label}
      className={cn(
        "relative grid w-full auto-cols-[minmax(min-content,1fr)] grid-flow-col gap-0.5 rounded-(--r-seg) bg-neutral-bg p-1",
        "max-sm:overflow-x-auto max-sm:[&>button>span]:whitespace-normal max-sm:[&>button]:justify-center max-sm:[&>button]:gap-1.5 max-sm:[&>button]:px-2",
        "max-sm:has-[>button:nth-of-type(4)]:grid-flow-row max-sm:has-[>button:nth-of-type(4)]:grid-cols-2 max-sm:has-[>button:nth-of-type(4)]:[&>button]:justify-between max-sm:has-[>button:nth-of-type(4)]:[&>button]:gap-2 max-sm:has-[>button:nth-of-type(4)]:[&>button]:px-3",
        "max-sm:has-[>button:nth-of-type(4)]:[&>button:last-of-type:nth-of-type(odd)]:col-span-2",
        "sm:flex sm:w-fit sm:max-w-full sm:flex-wrap",
        className,
      )}
    >
      {rect && (
        <span
          aria-hidden="true"
          data-testid="segmented-indicator"
          className="pointer-events-none absolute top-0 left-0 z-0 rounded-(--r-seg-indicator) bg-(--seg-indicator-bg) shadow-(--seg-indicator-shadow) transition-[transform,width,height] duration-(--dur-base) ease-(--ease-out)"
          style={{ transform: `translate(${rect.left}px, ${rect.top}px)`, width: rect.width, height: rect.height }}
        />
      )}
      {children}
    </div>
  );
}
