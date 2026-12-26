import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { DescriptionList } from '@/components/DescriptionList';

const ITEMS = [
  { label: 'Actor', value: 'Ana Pérez' },
  { label: 'Fecha', value: '10/03/2026', className: 'tabular-nums' },
];

describe('DescriptionList', () => {
  it('rendersEachLabelAsATermWithItsValueAsTheDescription', () => {
    render(<DescriptionList items={ITEMS} />);

    expect(screen.getByText('Actor').tagName).toBe('DT');
    expect(screen.getByText('Ana Pérez').tagName).toBe('DD');
    expect(screen.getByText('Fecha').tagName).toBe('DT');
  });

  it('appliesTheValueClassNameOfTheItem', () => {
    render(<DescriptionList items={ITEMS} />);

    expect(screen.getByText('10/03/2026')).toHaveClass('tabular-nums');
  });

  it('usesTheGivenLabelWidthForTheFirstColumn', () => {
    const { container } = render(<DescriptionList items={ITEMS} labelWidth="220px" />);

    expect(container.querySelector('dl')).toHaveStyle({ gridTemplateColumns: '220px minmax(0, 1fr)' });
  });

  it('acceptsNodesAsValues', () => {
    render(<DescriptionList items={[{ label: 'Rol', value: <span>Director</span> }]} />);

    expect(screen.getByText('Director').closest('dd')).toBeInTheDocument();
  });
});
