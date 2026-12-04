import { Children } from 'react';

export function Stagger({ children, as: Component = 'div', className, delayStep = 40, maxItems = 6 }) {
  return (
    <>
      {Children.map(children, (child, index) => (
        <Component
          key={child?.key ?? index}
          className={typeof className === 'function' ? className(child, index) : className}
          style={{
            animation: 'stagger-in var(--dur-base) var(--ease-out) both',
            animationDelay: `${Math.min(index, maxItems - 1) * delayStep}ms`,
          }}
        >
          {child}
        </Component>
      ))}
    </>
  );
}
