import { render } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { Stagger } from './Stagger';

function delays(count, props) {
  const { container } = render(
    <Stagger {...props}>
      {Array.from({ length: count }, (_, i) => <span key={i}>Item {i}</span>)}
    </Stagger>,
  );
  return Array.from(container.children).map((el) => el.style.animationDelay);
}

describe('Stagger', () => {
  it('steps 40ms between the first elements', () => {
    expect(delays(3)).toEqual(['0ms', '40ms', '80ms']);
  });

  it('caps the delay at the sixth element so long lists never wait longer than 200ms', () => {
    const result = delays(30);
    expect(Math.max(...result.map((d) => parseInt(d, 10)))).toBe(200);
    expect(result[5]).toBe('200ms');
    expect(result[29]).toBe('200ms');
  });

  it('uses the motion tokens instead of literal duration and curve', () => {
    const { container } = render(<Stagger><span>a</span></Stagger>);
    expect(container.firstChild.style.animation).toContain('var(--dur-base)');
    expect(container.firstChild.style.animation).toContain('var(--ease-out)');
  });
});
