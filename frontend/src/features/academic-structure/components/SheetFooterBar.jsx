export function SheetFooterBar({ summary, children }) {
  return (
    <div className="flex flex-col gap-2 border-t border-border bg-popover px-4 py-3 pb-[calc(12px+env(safe-area-inset-bottom,0px))] md:flex-row md:items-center md:justify-between">
      <b className="text-size-13 tabular-nums text-ink">{summary}</b>
      <div className="flex gap-2 md:justify-end">{children}</div>
    </div>
  );
}
