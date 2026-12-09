import { useCallback, useEffect, useRef, useState } from 'react';
import { CircleCheckIcon, InfoIcon, OctagonXIcon, TriangleAlertIcon } from 'lucide-react';
import { dismissToast, useToastList } from '@/components/ui/toast-store';
import { useToastTimer } from '@/components/ui/useToastTimer';

const TOAST_ICON_BY_TYPE = {
  success: CircleCheckIcon,
  info: InfoIcon,
  warning: TriangleAlertIcon,
  error: OctagonXIcon,
};

const TOAST_BUTTON_BASE =
  'flex h-6 shrink-0 cursor-pointer items-center rounded-[4px] px-2 text-size-12 font-medium focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)';

let focusReturnTarget = null;

function isFocusLatestToastShortcut(event) {
  return event.code === 'KeyT' && event.altKey && !event.ctrlKey && !event.metaKey && !event.shiftKey;
}

function ToastItem({ item, focusRequest }) {
  const elementRef = useRef(null);
  const [hovered, setHovered] = useState(false);
  const [focused, setFocused] = useState(false);
  const dismiss = useCallback(() => {
    const keepsFocus = elementRef.current?.contains(document.activeElement);
    dismissToast(item.id);
    if (keepsFocus && focusReturnTarget?.isConnected) focusReturnTarget.focus();
    focusReturnTarget = null;
  }, [item.id]);

  useToastTimer({ duration: item.duration, version: item.version, paused: hovered || focused, onExpire: dismiss });

  const requestAtMountRef = useRef(focusRequest);

  useEffect(() => {
    if (focusRequest !== requestAtMountRef.current && focusRequest?.id === item.id) elementRef.current?.focus();
  }, [focusRequest, item.id]);

  const Icon = TOAST_ICON_BY_TYPE[item.type];

  return (
    <div
      ref={elementRef}
      tabIndex={0}
      onPointerEnter={() => setHovered(true)}
      onPointerLeave={() => setHovered(false)}
      onFocus={(event) => {
        setFocused(true);
        if (event.relatedTarget && !event.currentTarget.contains(event.relatedTarget)) {
          focusReturnTarget = event.relatedTarget;
        }
      }}
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget)) setFocused(false);
      }}
      onKeyDown={(event) => {
        if (event.key === 'Escape') dismiss();
      }}
      className="pointer-events-auto flex items-center gap-1.5 rounded-control border border-border bg-surface p-4 font-toast text-size-13 wrap-anywhere text-ink shadow-(--sh-toast) animate-in fade-in-0 slide-in-from-bottom-4 duration-(--dur-slow) ease-standard focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-(--focus-ring)"
    >
      {Icon && (
        <span aria-hidden="true" className="-ml-[3px] mr-1 flex size-4 shrink-0 items-center">
          <Icon className="-ml-px size-4" />
        </span>
      )}
      <div className="flex min-w-0 flex-1 flex-col gap-0.5">
        <p className="font-medium leading-normal">{item.message}</p>
        {item.description && <p className="leading-[1.4] text-(--toast-description)">{item.description}</p>}
      </div>
      {(item.action || item.cancel) && (
        <div className="ml-auto flex shrink-0 items-center gap-1.5">
          {item.action && (
            <button
              type="button"
              className={`${TOAST_BUTTON_BASE} bg-ink text-surface`}
              onClick={() => {
                item.action.onClick?.();
                dismiss();
              }}
            >
              {item.action.label}
            </button>
          )}
          {item.cancel && (
            <button
              type="button"
              className={`${TOAST_BUTTON_BASE} bg-(--toast-cancel-bg) text-ink`}
              onClick={() => {
                item.cancel.onClick?.();
                dismiss();
              }}
            >
              {item.cancel.label}
            </button>
          )}
        </div>
      )}
    </div>
  );
}

export function Toaster() {
  const toasts = useToastList();
  const [focusRequest, setFocusRequest] = useState(null);

  useEffect(() => {
    function focusLatestToast(event) {
      const latest = toasts[toasts.length - 1];
      if (!latest || !isFocusLatestToastShortcut(event)) return;
      event.preventDefault();
      focusReturnTarget = document.activeElement;
      setFocusRequest({ id: latest.id });
    }
    document.addEventListener('keydown', focusLatestToast);
    return () => document.removeEventListener('keydown', focusLatestToast);
  }, [toasts]);

  const politeToasts = toasts.filter((item) => item.type !== 'error');
  const urgentToasts = toasts.filter((item) => item.type === 'error');

  return (
    <div className="pointer-events-none fixed right-6 bottom-6 z-[999999999] flex w-[356px] flex-col font-toast max-[600px]:right-4 max-[600px]:bottom-4 max-[600px]:w-[calc(100vw-2rem)]">
      <div role="status" aria-live="polite" className="pointer-events-none flex flex-col gap-3.5">
        {politeToasts.map((item) => (
          <ToastItem key={item.id} item={item} focusRequest={focusRequest} />
        ))}
      </div>
      <div role="alert" className="pointer-events-none mt-3.5 flex flex-col gap-3.5 empty:mt-0">
        {urgentToasts.map((item) => (
          <ToastItem key={item.id} item={item} focusRequest={focusRequest} />
        ))}
      </div>
    </div>
  );
}
