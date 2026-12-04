import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { act, fireEvent, render, screen } from '@testing-library/react';
import { axe } from '@/test/axe';
import { HeroSlider, HERO_ROTATION_MS } from '@/components/HeroSlider';

const originalMatchMedia = window.matchMedia;

function stubMedia({ reducedMotion = false, hover = true } = {}) {
  window.matchMedia = (query) => ({
    matches: query.includes('prefers-reduced-motion') ? reducedMotion : query.includes('hover: hover') ? hover : false,
    addEventListener() {},
    removeEventListener() {},
  });
}

function makeSlides(count) {
  return Array.from({ length: count }, (_, position) => ({
    key: `slide-${position}`,
    tone: 'surface',
    content: (
      <>
        <h2>{`Título ${position + 1}`}</h2>
        <a href="/destino">{`Acción ${position + 1}`}</a>
      </>
    ),
  }));
}

function renderSlider(count = 3) {
  return render(<HeroSlider label="Novedades" slides={makeSlides(count)} />);
}

function activeTitle() {
  return screen.getByRole('heading', { level: 2 }).textContent;
}

function advance(ms) {
  act(() => {
    vi.advanceTimersByTime(ms);
  });
}

describe('HeroSlider', () => {
  beforeEach(() => {
    vi.useFakeTimers();
    stubMedia();
  });

  afterEach(() => {
    vi.useRealTimers();
    window.matchMedia = originalMatchMedia;
  });

  it('renders nothing without slides', () => {
    const { container } = render(<HeroSlider label="Novedades" slides={[]} />);
    expect(container).toBeEmptyDOMElement();
  });

  it('shows a single slide without carousel semantics, controls or rotation', () => {
    renderSlider(1);

    expect(screen.getByRole('region', { name: 'Novedades' })).not.toHaveAttribute('aria-roledescription');
    expect(screen.queryByRole('button')).not.toBeInTheDocument();
    expect(screen.queryByRole('group')).not.toBeInTheDocument();
    advance(HERO_ROTATION_MS * 3);
    expect(activeTitle()).toBe('Título 1');
  });

  it('announces itself as a carousel with numbered slides and hides the inactive ones', () => {
    renderSlider(3);

    expect(screen.getByRole('region', { name: 'Novedades' })).toHaveAttribute('aria-roledescription', 'carrusel');
    const slides = screen.getAllByRole('group', { hidden: true });
    expect(slides.map((slide) => slide.getAttribute('aria-label'))).toEqual(['1 de 3', '2 de 3', '3 de 3']);
    slides.forEach((slide) => expect(slide).toHaveAttribute('aria-roledescription', 'diapositiva'));
    expect(slides[0]).not.toHaveAttribute('aria-hidden');
    expect(slides[0]).not.toHaveAttribute('inert');
    expect(slides[1]).toHaveAttribute('aria-hidden', 'true');
    expect(slides[1]).toHaveAttribute('inert');
    expect(slides[2]).toHaveAttribute('inert');
    expect(screen.queryByRole('link', { name: 'Acción 2' })).not.toBeInTheDocument();
  });

  it('puts the pause button first in the DOM', () => {
    renderSlider(3);

    const region = screen.getByRole('region', { name: 'Novedades' });
    expect(region.querySelector('button')).toHaveAccessibleName('Pausar rotación automática');
  });

  it('rotates every 6 seconds and wraps around', () => {
    renderSlider(3);

    advance(HERO_ROTATION_MS - 1);
    expect(activeTitle()).toBe('Título 1');
    advance(1);
    expect(activeTitle()).toBe('Título 2');
    advance(HERO_ROTATION_MS * 2);
    expect(activeTitle()).toBe('Título 1');
  });

  it('keeps the live region off while rotating and polite when it does not rotate by itself', () => {
    renderSlider(2);
    const track = screen.getAllByRole('group', { hidden: true })[0].parentElement;

    expect(track).toHaveAttribute('aria-live', 'off');
    fireEvent.click(screen.getByRole('button', { name: 'Pausar rotación automática' }));
    expect(track).toHaveAttribute('aria-live', 'polite');
  });

  it('pauses with the explicit button and resumes from it', () => {
    renderSlider(3);

    fireEvent.click(screen.getByRole('button', { name: 'Pausar rotación automática' }));
    advance(HERO_ROTATION_MS * 3);
    expect(activeTitle()).toBe('Título 1');

    fireEvent.click(screen.getByRole('button', { name: 'Reanudar rotación automática' }));
    advance(HERO_ROTATION_MS);
    expect(activeTitle()).toBe('Título 2');
  });

  it('keeps rotating after resuming even when the pointer is still over the carousel', () => {
    renderSlider(3);
    const region = screen.getByRole('region', { name: 'Novedades' });

    fireEvent.mouseEnter(region);
    fireEvent.click(screen.getByRole('button', { name: 'Pausar rotación automática' }));
    fireEvent.click(screen.getByRole('button', { name: 'Reanudar rotación automática' }));
    advance(HERO_ROTATION_MS);

    expect(activeTitle()).toBe('Título 2');
  });

  it('pauses while the pointer hovers on devices with hover and resumes on leave', () => {
    renderSlider(3);
    const region = screen.getByRole('region', { name: 'Novedades' });

    fireEvent.mouseEnter(region);
    advance(HERO_ROTATION_MS * 2);
    expect(activeTitle()).toBe('Título 1');
    fireEvent.mouseLeave(region);
    advance(HERO_ROTATION_MS);
    expect(activeTitle()).toBe('Título 2');
  });

  it('ignores hover on touch devices', () => {
    stubMedia({ hover: false });
    renderSlider(3);

    fireEvent.mouseEnter(screen.getByRole('region', { name: 'Novedades' }));
    advance(HERO_ROTATION_MS);
    expect(activeTitle()).toBe('Título 2');
  });

  it('pauses while focus is inside and resumes when it leaves', () => {
    renderSlider(3);
    const next = screen.getByRole('button', { name: 'Diapositiva siguiente' });

    act(() => next.focus());
    advance(HERO_ROTATION_MS * 2);
    expect(activeTitle()).toBe('Título 1');
    act(() => next.blur());
    advance(HERO_ROTATION_MS);
    expect(activeTitle()).toBe('Título 2');
  });

  it('pauses while the tab is hidden', () => {
    renderSlider(3);

    Object.defineProperty(document, 'hidden', { configurable: true, get: () => true });
    act(() => {
      document.dispatchEvent(new Event('visibilitychange'));
    });
    advance(HERO_ROTATION_MS * 2);
    expect(activeTitle()).toBe('Título 1');

    Object.defineProperty(document, 'hidden', { configurable: true, get: () => false });
    act(() => {
      document.dispatchEvent(new Event('visibilitychange'));
    });
    advance(HERO_ROTATION_MS);
    expect(activeTitle()).toBe('Título 2');
  });

  it('stays stopped after a manual change until the user resumes it', () => {
    renderSlider(3);

    fireEvent.click(screen.getByRole('button', { name: 'Diapositiva siguiente' }));
    expect(activeTitle()).toBe('Título 2');
    advance(HERO_ROTATION_MS * 3);
    expect(activeTitle()).toBe('Título 2');
    expect(screen.getByRole('button', { name: 'Reanudar rotación automática' })).toBeInTheDocument();
  });

  it('moves with the previous and next buttons wrapping at the ends', () => {
    renderSlider(3);

    fireEvent.click(screen.getByRole('button', { name: 'Diapositiva anterior' }));
    expect(activeTitle()).toBe('Título 3');
    fireEvent.click(screen.getByRole('button', { name: 'Diapositiva siguiente' }));
    expect(activeTitle()).toBe('Título 1');
  });

  it('jumps to a slide from its dot and marks the current one', () => {
    renderSlider(3);

    fireEvent.click(screen.getByRole('button', { name: 'Ir a la diapositiva 3 de 3' }));
    expect(activeTitle()).toBe('Título 3');
    expect(screen.getByRole('button', { name: 'Ir a la diapositiva 3 de 3' })).toHaveAttribute('aria-current', 'true');
    expect(screen.getByRole('button', { name: 'Ir a la diapositiva 1 de 3' })).not.toHaveAttribute('aria-current');
  });

  it('changes slide with the arrow keys', () => {
    renderSlider(3);
    const region = screen.getByRole('region', { name: 'Novedades' });

    fireEvent.keyDown(region, { key: 'ArrowRight' });
    expect(activeTitle()).toBe('Título 2');
    fireEvent.keyDown(region, { key: 'ArrowLeft' });
    fireEvent.keyDown(region, { key: 'ArrowLeft' });
    expect(activeTitle()).toBe('Título 3');
  });

  it('changes slide by swiping on touch screens only', () => {
    renderSlider(3);
    const track = screen.getAllByRole('group', { hidden: true })[0].parentElement;

    fireEvent.pointerDown(track, { pointerType: 'touch', clientX: 200 });
    fireEvent.pointerUp(track, { pointerType: 'touch', clientX: 100 });
    expect(activeTitle()).toBe('Título 2');

    fireEvent.pointerDown(track, { pointerType: 'touch', clientX: 100 });
    fireEvent.pointerUp(track, { pointerType: 'touch', clientX: 130 });
    expect(activeTitle()).toBe('Título 2');

    fireEvent.pointerDown(track, { pointerType: 'mouse', clientX: 100 });
    fireEvent.pointerUp(track, { pointerType: 'mouse', clientX: 300 });
    expect(activeTitle()).toBe('Título 2');

    fireEvent.pointerDown(track, { pointerType: 'touch', clientX: 100 });
    fireEvent.pointerUp(track, { pointerType: 'touch', clientX: 200 });
    expect(activeTitle()).toBe('Título 1');
  });

  it('moves focus to the new slide when an arrow key is pressed inside a slide', () => {
    renderSlider(3);
    const link = screen.getByRole('link', { name: 'Acción 1' });
    link.focus();

    fireEvent.keyDown(link, { key: 'ArrowRight' });

    const slides = screen.getAllByRole('group', { hidden: true });
    expect(slides[1]).toHaveFocus();
    expect(document.body).not.toHaveFocus();
  });

  it('keeps focus on the control when an arrow key is pressed on it', () => {
    renderSlider(3);
    const next = screen.getByRole('button', { name: 'Diapositiva siguiente' });
    next.focus();

    fireEvent.keyDown(next, { key: 'ArrowRight' });

    expect(activeTitle()).toBe('Título 2');
    expect(next).toHaveFocus();
  });

  it('follows the link of a call to action activated by keyboard after a swipe', () => {
    renderSlider(3);
    const swiped = screen.getByRole('link', { name: 'Acción 1' });

    fireEvent.pointerDown(swiped, { pointerType: 'touch', clientX: 200 });
    fireEvent.pointerUp(swiped, { pointerType: 'touch', clientX: 100 });
    const link = screen.getByRole('link', { name: 'Acción 2' });
    fireEvent.keyDown(link, { key: 'Enter' });

    expect(fireEvent.click(link)).toBe(true);
  });

  it('forgets a swipe that the browser cancels', () => {
    renderSlider(3);
    const track = screen.getAllByRole('group', { hidden: true })[0].parentElement;

    fireEvent.pointerDown(track, { pointerType: 'touch', clientX: 200 });
    fireEvent.pointerCancel(track, { pointerType: 'touch' });
    fireEvent.pointerUp(track, { pointerType: 'touch', clientX: 100 });

    expect(activeTitle()).toBe('Título 1');
  });

  it('does not follow the link of a call to action under a swipe', () => {
    renderSlider(3);
    const track = screen.getAllByRole('group', { hidden: true })[0].parentElement;
    const link = screen.getByRole('link', { name: 'Acción 1' });

    fireEvent.pointerDown(link, { pointerType: 'touch', clientX: 200 });
    fireEvent.pointerUp(link, { pointerType: 'touch', clientX: 100 });
    const swipeClick = fireEvent.click(link);

    expect(activeTitle()).toBe('Título 2');
    expect(swipeClick).toBe(false);
    expect(track).toBeInTheDocument();

    const tapClick = fireEvent.click(screen.getByRole('link', { name: 'Acción 2' }));
    expect(tapClick).toBe(true);
  });

  describe('with reduced motion', () => {
    beforeEach(() => stubMedia({ reducedMotion: true }));

    it('does not rotate and has no pause button but keeps arrows and dots', () => {
      renderSlider(3);

      advance(HERO_ROTATION_MS * 3);
      expect(activeTitle()).toBe('Título 1');
      expect(screen.queryByRole('button', { name: /rotación automática/ })).not.toBeInTheDocument();
      fireEvent.click(screen.getByRole('button', { name: 'Diapositiva siguiente' }));
      expect(activeTitle()).toBe('Título 2');
      expect(screen.getByRole('button', { name: 'Ir a la diapositiva 1 de 3' })).toBeInTheDocument();
    });

    it('announces changes politely because nothing moves by itself', () => {
      renderSlider(3);

      expect(screen.getAllByRole('group', { hidden: true })[0].parentElement).toHaveAttribute('aria-live', 'polite');
    });
  });

  it('has no accessibility violations', async () => {
    vi.useRealTimers();
    const { container } = renderSlider(3);

    expect(await axe(container)).toHaveNoViolations();
  });
});
