import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it } from 'vitest';
import { Tabs, TabsList, TabsTrigger } from './tabs';

function renderLine() {
  return render(
    <Tabs defaultValue="summary">
      <TabsList variant="line">
        <TabsTrigger value="summary">Resumen</TabsTrigger>
        <TabsTrigger value="detail">Detalle</TabsTrigger>
      </TabsList>
    </Tabs>,
  );
}

describe('Tabs', () => {
  it('line list is a bordered strip with no filled background', () => {
    renderLine();
    expect(screen.getByRole('tablist')).toHaveClass('border-b', 'border-border', 'bg-transparent', 'rounded-none');
  });

  it('active line trigger uses the accent underline like the top bar', () => {
    renderLine();
    expect(screen.getByRole('tab', { name: 'Resumen' })).toHaveClass('data-active:border-b-(--accent)', 'data-active:text-(--accent)', 'hover:bg-neutral-bg');
  });

  it('active line trigger exposes role tab and selected state', () => {
    renderLine();
    expect(screen.getByRole('tab', { name: 'Resumen' })).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByRole('tab', { name: 'Detalle' })).toHaveAttribute('aria-selected', 'false');
  });
});

describe('Tabs segmented', () => {
  function renderSegmented() {
    return render(
      <Tabs defaultValue="all">
        <TabsList variant="segmented">
          <TabsTrigger value="all">Todos</TabsTrigger>
          <TabsTrigger value="open">Abiertos</TabsTrigger>
        </TabsList>
      </Tabs>,
    );
  }

  it('keeps tablist and tab roles with aria-selected following the selection', async () => {
    const user = userEvent.setup();
    renderSegmented();
    expect(screen.getByRole('tablist')).toBeInTheDocument();
    expect(screen.getByRole('tab', { name: 'Todos' })).toHaveAttribute('aria-selected', 'true');
    await user.click(screen.getByRole('tab', { name: 'Abiertos' }));
    expect(screen.getByRole('tab', { name: 'Abiertos' })).toHaveAttribute('aria-selected', 'true');
    expect(screen.getByRole('tab', { name: 'Todos' })).toHaveAttribute('aria-selected', 'false');
  });

  it('renders a decorative indicator animated with the motion scale tokens', () => {
    renderSegmented();
    const indicator = document.querySelector('[data-slot="tabs-indicator"]');
    expect(indicator).toHaveAttribute('aria-hidden', 'true');
    expect(indicator).toHaveClass('duration-base', 'ease-standard');
    expect(indicator.className).not.toMatch(/transition-all/);
  });

  it('does not render the indicator in other variants', () => {
    renderLine();
    expect(document.querySelector('[data-slot="tabs-indicator"]')).toBeNull();
  });

  it('no trigger variant uses transition-all', () => {
    renderLine();
    expect(screen.getByRole('tab', { name: 'Resumen' }).className).not.toMatch(/transition-all/);
  });
});
