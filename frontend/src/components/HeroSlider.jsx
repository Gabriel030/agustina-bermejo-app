import { useCallback, useEffect, useRef, useState } from 'react';
import { ChevronLeft, ChevronRight, Pause, Play } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { useMediaQuery } from '@/hooks/useMediaQuery';
import { cn } from '@/lib/utils';

export const HERO_ROTATION_MS = 6000;
const SWIPE_THRESHOLD_PX = 40;

const TONE_CLASSES = {
  accent: 'bg-accent-soft',
  highlight: 'bg-highlight-bg',
  surface: 'bg-surface',
};

function useDocumentHidden() {
  const [hidden, setHidden] = useState(() => document.hidden);
  useEffect(() => {
    const onChange = () => setHidden(document.hidden);
    document.addEventListener('visibilitychange', onChange);
    return () => document.removeEventListener('visibilitychange', onChange);
  }, []);
  return hidden;
}

function useHeroSliderState(count) {
  const reducedMotion = useMediaQuery('(prefers-reduced-motion: reduce)');
  const canHover = useMediaQuery('(hover: hover)');
  const documentHidden = useDocumentHidden();
  const [index, setIndex] = useState(0);
  const [userPaused, setUserPaused] = useState(false);
  const [resumedByUser, setResumedByUser] = useState(false);
  const [hovering, setHovering] = useState(false);
  const [focusWithin, setFocusWithin] = useState(false);

  const current = Math.min(index, Math.max(count - 1, 0));
  const interrupted = hovering || focusWithin;
  const playing = count > 1 && !reducedMotion && !userPaused && !documentHidden && (resumedByUser || !interrupted);

  useEffect(() => {
    if (!playing) return undefined;
    const timer = setInterval(() => setIndex((value) => (Math.min(value, count - 1) + 1) % count), HERO_ROTATION_MS);
    return () => clearInterval(timer);
  }, [playing, count]);

  const goTo = useCallback(
    (target) => {
      setIndex((target + count) % count);
      setUserPaused(true);
      setResumedByUser(false);
    },
    [count],
  );

  const togglePause = () => {
    if (userPaused) {
      setUserPaused(false);
      setResumedByUser(true);
    } else {
      setUserPaused(true);
      setResumedByUser(false);
    }
  };

  return {
    current,
    playing,
    userPaused,
    reducedMotion,
    goTo,
    togglePause,
    onPointerHoverStart: () => canHover && setHovering(true),
    onPointerHoverEnd: () => setHovering(false),
    onFocusIn: () => setFocusWithin(true),
    onFocusOut: () => setFocusWithin(false),
  };
}

function DotButton({ active, label, onClick }) {
  return (
    <Button
      type="button"
      variant="ghost"
      aria-label={label}
      aria-current={active ? 'true' : undefined}
      onClick={onClick}
      className="relative size-11 p-0 hover:bg-transparent md:h-9 md:w-7"
    >
      <span
        aria-hidden="true"
        className={cn(
          'absolute top-1/2 left-1/2 size-2 -translate-x-1/2 -translate-y-1/2 rounded-full bg-ink-soft transition-opacity duration-(--dur-fast) ease-standard motion-reduce:transition-none',
          active && 'opacity-0',
        )}
      />
      <span
        aria-hidden="true"
        className={cn(
          'absolute top-1/2 left-1/2 h-2 w-6 -translate-x-1/2 -translate-y-1/2 origin-center rounded-full bg-primary opacity-0 transition-[transform,opacity] duration-(--dur-base) ease-standard motion-reduce:transition-none',
          active ? 'scale-x-100 opacity-100' : 'scale-x-[0.3333]',
        )}
      />
    </Button>
  );
}

function HeroSliderControls({ count, state }) {
  const { current, userPaused, reducedMotion, goTo, togglePause } = state;
  return (
    <div className="order-2 flex items-center gap-1 border-t border-border bg-surface px-2 py-1 max-sm:justify-between md:px-4 md:py-2">
      {!reducedMotion && (
        <Button
          type="button"
          variant="ghost"
          size="icon"
          className="size-11 text-ink-soft md:size-9"
          aria-label={userPaused ? 'Reanudar rotación automática' : 'Pausar rotación automática'}
          onClick={togglePause}
        >
          {userPaused ? <Play className="size-4" aria-hidden="true" /> : <Pause className="size-4" aria-hidden="true" />}
        </Button>
      )}
      <Button
        type="button"
        variant="ghost"
        size="icon"
        className="size-11 text-ink-soft md:size-9"
        aria-label="Diapositiva anterior"
        onClick={() => goTo(current - 1)}
      >
        <ChevronLeft className="size-4" aria-hidden="true" />
      </Button>
      <ul className="m-0 flex list-none items-center p-0">
        {Array.from({ length: count }).map((_, position) => (
          <li key={position}>
            <DotButton
              active={position === current}
              label={`Ir a la diapositiva ${position + 1} de ${count}`}
              onClick={() => goTo(position)}
            />
          </li>
        ))}
      </ul>
      <Button
        type="button"
        variant="ghost"
        size="icon"
        className="size-11 text-ink-soft md:size-9"
        aria-label="Diapositiva siguiente"
        onClick={() => goTo(current + 1)}
      >
        <ChevronRight className="size-4" aria-hidden="true" />
      </Button>
    </div>
  );
}

export function HeroSlider({ label, slides }) {
  const count = slides.length;
  const state = useHeroSliderState(count);
  const swipeStartX = useRef(null);
  const swipeHappened = useRef(false);
  const slideRefs = useRef([]);
  const focusSlideOnChange = useRef(false);
  const { current, playing, goTo } = state;
  const carousel = count > 1;

  useEffect(() => {
    if (!focusSlideOnChange.current) return;
    focusSlideOnChange.current = false;
    slideRefs.current[current]?.focus();
  }, [current]);

  if (count === 0) return null;

  const onKeyDown = (event) => {
    swipeHappened.current = false;
    if (!carousel) return;
    if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') return;
    focusSlideOnChange.current = slideRefs.current.some((slide) => slide?.contains(event.target));
    goTo(event.key === 'ArrowLeft' ? current - 1 : current + 1);
  };
  const onPointerDown = (event) => {
    swipeHappened.current = false;
    if (event.pointerType === 'touch') swipeStartX.current = event.clientX;
  };
  const onPointerUp = (event) => {
    if (swipeStartX.current === null) return;
    const delta = event.clientX - swipeStartX.current;
    swipeStartX.current = null;
    if (Math.abs(delta) > SWIPE_THRESHOLD_PX) {
      swipeHappened.current = true;
      goTo(delta < 0 ? current + 1 : current - 1);
    }
  };
  const onPointerCancel = () => {
    swipeStartX.current = null;
  };
  const onClickCapture = (event) => {
    if (!swipeHappened.current) return;
    swipeHappened.current = false;
    event.preventDefault();
    event.stopPropagation();
  };
  const onBlur = (event) => {
    if (!event.currentTarget.contains(event.relatedTarget)) state.onFocusOut();
  };

  return (
    <section
      aria-label={label}
      aria-roledescription={carousel ? 'carrusel' : undefined}
      className="flex flex-col overflow-hidden rounded-card border border-border bg-surface"
      onKeyDown={onKeyDown}
      onMouseEnter={state.onPointerHoverStart}
      onMouseLeave={state.onPointerHoverEnd}
      onFocus={state.onFocusIn}
      onBlur={onBlur}
    >
      {carousel && <HeroSliderControls count={count} state={state} />}
      <div
        className="grid touch-pan-y"
        aria-live={carousel && !playing ? 'polite' : 'off'}
        onPointerDown={carousel ? onPointerDown : undefined}
        onPointerUp={carousel ? onPointerUp : undefined}
        onPointerCancel={carousel ? onPointerCancel : undefined}
        onClickCapture={carousel ? onClickCapture : undefined}
      >
        {slides.map((slide, position) => {
          const active = position === current;
          return (
            <div
              key={slide.key}
              ref={(node) => {
                slideRefs.current[position] = node;
              }}
              tabIndex={-1}
              role={carousel ? 'group' : undefined}
              aria-roledescription={carousel ? 'diapositiva' : undefined}
              aria-label={carousel ? `${position + 1} de ${count}` : undefined}
              aria-hidden={active ? undefined : true}
              inert={!active}
              data-active={active}
              className={cn(
                'col-start-1 row-start-1 outline-none transition-[opacity,visibility] duration-(--dur-base) ease-standard motion-reduce:transition-none',
                TONE_CLASSES[slide.tone] ?? TONE_CLASSES.surface,
                active ? 'visible opacity-100' : 'invisible opacity-0',
              )}
            >
              <div
                className={cn(
                  'grid h-full items-center gap-x-8 gap-y-3.5 px-4 py-5 transition-transform duration-(--dur-slow) ease-standard motion-reduce:transition-none sm:grid-cols-[minmax(0,1fr)_auto] sm:px-8 sm:py-7 md:min-h-52',
                  active ? 'translate-x-0' : 'translate-x-(--enter-distance) motion-reduce:translate-x-0',
                )}
              >
                {slide.content}
              </div>
            </div>
          );
        })}
      </div>
    </section>
  );
}
