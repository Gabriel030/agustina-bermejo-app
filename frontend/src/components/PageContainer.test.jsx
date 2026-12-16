import { createRef } from 'react';
import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { PageContainer } from '@/components/PageContainer';
import { MemoryRouter } from 'react-router-dom';

describe('PageContainer', () => {
  it('renders the page title as a heading and the header action', () => {
    render(
      <PageContainer title="Gestión académica" action={<button type="button">Nueva materia</button>}>
        <p>contenido</p>
      </PageContainer>,
    );

    expect(screen.getByRole('heading', { name: 'Gestión académica' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Nueva materia' })).toBeInTheDocument();
    expect(screen.getByText('contenido')).toBeInTheDocument();
  });

  it('lets the description wrap instead of truncating it', () => {
    render(
      <PageContainer title="Mails simulados" description="Los mails que el sistema enviaría en producción.">
        <p>contenido</p>
      </PageContainer>,
    );

    expect(screen.getByText('Los mails que el sistema enviaría en producción.')).not.toHaveClass('truncate');
  });

  it('renders a breadcrumb with two or more levels before the title', () => {
    render(
      <MemoryRouter>
        <PageContainer title="Notas" breadcrumb={[{ label: 'Oferta', to: '/oferta' }, { label: 'Notas' }]}>
          <p>contenido</p>
        </PageContainer>
      </MemoryRouter>,
    );

    const nav = screen.getByRole('navigation', { name: 'Ruta de navegación' });
    const heading = screen.getByRole('heading', { name: 'Notas' });
    expect(nav.compareDocumentPosition(heading) & Node.DOCUMENT_POSITION_FOLLOWING).toBeTruthy();
  });

  it('renders no breadcrumb with a single level', () => {
    render(
      <MemoryRouter>
        <PageContainer title="Notas" breadcrumb={[{ label: 'Notas' }]}>
          <p>contenido</p>
        </PageContainer>
      </MemoryRouter>,
    );

    expect(screen.queryByRole('navigation', { name: 'Ruta de navegación' })).not.toBeInTheDocument();
  });

  it('renders no header when there is neither title nor action', () => {
    render(
      <PageContainer>
        <p>contenido</p>
      </PageContainer>,
    );

    expect(screen.queryByRole('heading')).not.toBeInTheDocument();
  });
});

describe('PageContainer title help', () => {
  it('rendersTheHelpControlBesideTheHeadingWithoutPuttingItInsideTheHeadingName', () => {
    render(
      <PageContainer title="Cierres de comisión" titleHelp={<button type="button">Qué es esta pantalla</button>}>
        <p>contenido</p>
      </PageContainer>,
    );

    expect(screen.getByRole('heading', { name: 'Cierres de comisión' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Qué es esta pantalla' })).toBeInTheDocument();
  });
});

describe('PageContainer title size and back link', () => {
  it('sizesTheTitleWithThePageTitleToken', () => {
    render(
      <PageContainer title="Gestión académica">
        <p>contenido</p>
      </PageContainer>,
    );

    const heading = screen.getByRole('heading', { name: 'Gestión académica' });
    expect(heading).toHaveClass('text-size-page-title');
    expect(heading).not.toHaveClass('text-2xl');
  });

  it('rendersTheBackLinkBeforeTheTitleWhenBackIsGiven', () => {
    render(
      <MemoryRouter>
        <PageContainer title="Ana Pérez" back={{ to: '/director/egresos', label: 'Egresos' }}>
          <p>contenido</p>
        </PageContainer>
      </MemoryRouter>,
    );

    const link = screen.getByRole('link', { name: 'Egresos' });
    expect(link).toHaveAttribute('href', '/director/egresos');
    expect(link.compareDocumentPosition(screen.getByRole('heading', { name: 'Ana Pérez' }))).toBe(Node.DOCUMENT_POSITION_FOLLOWING);
  });

  it('rendersNoBackLinkByDefault', () => {
    render(
      <PageContainer title="Gestión académica">
        <p>contenido</p>
      </PageContainer>,
    );

    expect(screen.queryByRole('link')).not.toBeInTheDocument();
  });
});

describe('PageContainer back navigation and title props', () => {
  it('wrapsTheBackLinkInARouteNavigationWithATouchSizedTarget', () => {
    render(
      <MemoryRouter>
        <PageContainer title="Ana Pérez" back={{ to: '/director/egresos', label: 'Egresos' }}>
          <p>contenido</p>
        </PageContainer>
      </MemoryRouter>,
    );

    expect(screen.getByRole('navigation', { name: 'Ruta' })).toContainElement(screen.getByRole('link', { name: 'Egresos' }));
    expect(screen.getByRole('link', { name: 'Egresos' })).toHaveClass('min-h-11');
  });

  it('forwardsTitlePropsToTheHeadingForFocusManagement', () => {
    const headingRef = createRef();
    render(
      <PageContainer title="Ana Pérez" titleProps={{ ref: headingRef, tabIndex: -1 }}>
        <p>contenido</p>
      </PageContainer>,
    );

    expect(headingRef.current).toBe(screen.getByRole('heading', { name: 'Ana Pérez' }));
    expect(headingRef.current).toHaveAttribute('tabindex', '-1');
  });
});
