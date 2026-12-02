import { render, screen } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { Button } from './button';
import { Input } from './input';
import { Textarea } from './textarea';
import { PasswordInput } from './password-input';
import { NativeSelect } from './native-select';
import { Select, SelectTrigger, SelectValue } from './select';
import { Checkbox } from './checkbox';
import { RadioGroup, RadioGroupItem } from './radio-group';
import { Switch } from './switch';
import { Toggle } from './toggle';
import { ToggleGroup, ToggleGroupItem } from './toggle-group';
import { Label } from './label';
import { Tooltip, TooltipContent, TooltipProvider, TooltipTrigger } from './tooltip';

const FOCUS_CLASSES = [
  'focus-visible:outline-2',
  'focus-visible:outline-offset-2',
  'focus-visible:outline-(--focus-ring)',
];

function renderControls() {
  return render(
    <TooltipProvider>
      <Button>Guardar</Button>
      <Input aria-label="Nombre" />
      <Textarea aria-label="Notas" />
      <PasswordInput aria-label="Clave" />
      <NativeSelect aria-label="Turno">
        <option>A</option>
      </NativeSelect>
      <Select>
        <SelectTrigger aria-label="Sede">
          <SelectValue />
        </SelectTrigger>
      </Select>
      <Checkbox aria-label="Acepto" />
      <RadioGroup aria-label="Opciones">
        <RadioGroupItem value="a" aria-label="Opción A" />
      </RadioGroup>
      <Switch aria-label="Avisos" />
      <Toggle aria-label="Negrita">B</Toggle>
      <ToggleGroup type="single" aria-label="Vista">
        <ToggleGroupItem value="a" aria-label="Lista">L</ToggleGroupItem>
      </ToggleGroup>
    </TooltipProvider>,
  );
}

describe('base controls focus and motion', () => {
  it('every focusable control draws a 2px outline with the focus ring token', () => {
    renderControls();
    const controls = [
      screen.getByRole('button', { name: 'Guardar' }),
      screen.getByLabelText('Nombre'),
      screen.getByLabelText('Notas'),
      screen.getByLabelText('Clave'),
      screen.getByRole('button', { name: 'Mostrar contraseña' }),
      screen.getByLabelText('Turno'),
      screen.getByRole('combobox', { name: 'Sede' }),
      screen.getByRole('checkbox', { name: 'Acepto' }),
      screen.getByRole('radio', { name: 'Opción A' }),
      screen.getByRole('switch', { name: 'Avisos' }),
      screen.getByRole('button', { name: 'Negrita' }),
      screen.getByRole('radio', { name: 'Lista' }),
    ];
    for (const control of controls) {
      expect(control).toHaveClass(...FOCUS_CLASSES);
      expect(control.className).not.toMatch(/focus-visible:ring-/);
      expect(control.className).not.toContain('outline-none');
    }
  });

  it('no control uses transition-all, literal durations or literal easings', () => {
    const { container } = renderControls();
    for (const element of container.querySelectorAll('*')) {
      const classes = element.getAttribute('class') ?? '';
      expect(classes).not.toContain('transition-all');
      expect(classes).not.toMatch(/duration-\[|ease-\[|cubic-bezier/);
    }
  });

  it('hover and active states never move or scale the control', () => {
    const { container } = renderControls();
    for (const variant of ['default', 'primary', 'outline', 'destructive', 'ghost']) {
      render(<Button variant={variant}>{variant}</Button>);
    }
    for (const element of [...container.querySelectorAll('*'), ...document.querySelectorAll('button')]) {
      const classes = element.getAttribute('class') ?? '';
      expect(classes).not.toMatch(/(hover|active):[^ ]*(translate|scale)/);
    }
  });

  it('transitions animate concrete properties with the motion tokens', () => {
    renderControls();
    const button = screen.getByRole('button', { name: 'Guardar' });
    expect(button).toHaveClass('transition-[color,background-color,border-color,box-shadow]', 'duration-(--dur-fast)', 'ease-standard');
    expect(screen.getByLabelText('Nombre')).toHaveClass('duration-(--dur-fast)', 'ease-standard');
  });
});

describe('Button size and touch target', () => {
  it('keeps the original heights', () => {
    render(
      <>
        <Button>Normal</Button>
        <Button size="lg">Grande</Button>
        <Button size="sm">Chico</Button>
        <Button size="xs">Mínimo</Button>
        <Button size="icon" aria-label="Icono" />
      </>,
    );
    expect(screen.getByRole('button', { name: 'Normal' })).toHaveClass('h-8');
    expect(screen.getByRole('button', { name: 'Grande' })).toHaveClass('h-9');
    expect(screen.getByRole('button', { name: 'Chico' })).toHaveClass('h-7');
    expect(screen.getByRole('button', { name: 'Mínimo' })).toHaveClass('h-6');
    expect(screen.getByRole('button', { name: 'Icono' })).toHaveClass('size-8');
  });

  it('default and larger sizes extend the touch target to 44px on mobile', () => {
    render(
      <>
        {['default', 'lg', 'icon', 'icon-lg'].map((size) => (
          <Button key={size} size={size}>{size}</Button>
        ))}
      </>,
    );
    for (const button of screen.getAllByRole('button')) {
      expect(button).toHaveClass('relative', 'max-md:after:min-h-11', 'max-md:after:min-w-11');
    }
  });

  it('small sizes do not enlarge their target so they never overlap neighbours', () => {
    render(
      <>
        {['xs', 'sm', 'icon-xs', 'icon-sm'].map((size) => (
          <Button key={size} size={size}>{size}</Button>
        ))}
      </>,
    );
    for (const button of screen.getAllByRole('button')) {
      expect(button.className).not.toContain('after:min-h-11');
    }
  });
});

describe('field sizes and targets', () => {
  it('text fields and selects keep the 32px height', () => {
    render(
      <>
        <Input aria-label="Nombre" />
        <NativeSelect aria-label="Turno" />
      </>,
    );
    expect(screen.getByLabelText('Nombre')).toHaveClass('h-8');
    expect(screen.getByLabelText('Turno')).toHaveClass('h-8');
  });

  it('checkbox and radio extend their target to 44px around the 16px box', () => {
    render(
      <>
        <Checkbox aria-label="Acepto" />
        <RadioGroup aria-label="Opciones">
          <RadioGroupItem value="a" aria-label="Opción A" />
        </RadioGroup>
      </>,
    );
    const spacingPx = 4;
    const targetPx = 16 + 2 * 3.5 * spacingPx;
    expect(targetPx).toBe(44);
    expect(screen.getByRole('checkbox')).toHaveClass('size-4', 'after:-inset-3.5');
    expect(screen.getByRole('radio')).toHaveClass('size-4', 'after:-inset-3.5');
  });

  it('password visibility toggle is reachable by keyboard and exposes its state', () => {
    render(<PasswordInput aria-label="Clave" />);
    const toggle = screen.getByRole('button', { name: 'Mostrar contraseña' });
    expect(toggle).not.toHaveAttribute('tabindex', '-1');
    expect(toggle).toHaveAttribute('aria-pressed', 'false');
    expect(toggle).toHaveClass('max-md:min-w-11', 'max-md:after:-inset-y-1.5');
  });

  it('password input reserves room for the 44px eye button on mobile', () => {
    render(<PasswordInput aria-label="Clave" />);
    expect(screen.getByLabelText('Clave')).toHaveClass('pr-8', 'max-md:pr-11');
  });

  it('label keeps its disabled styling bound to the peer control', () => {
    render(<Label htmlFor="x">Nombre</Label>);
    expect(screen.getByText('Nombre')).toHaveClass('peer-disabled:text-(--disabled-fg)');
  });
});

describe('Tooltip', () => {
  it('opens with role tooltip and fades without scaling', async () => {
    render(
      <TooltipProvider>
        <Tooltip defaultOpen>
          <TooltipTrigger>Ayuda</TooltipTrigger>
          <TooltipContent>Detalle</TooltipContent>
        </Tooltip>
      </TooltipProvider>,
    );
    const tooltip = await screen.findByRole('tooltip');
    expect(tooltip).toHaveTextContent('Detalle');
    const content = document.querySelector('[data-slot="tooltip-content"]');
    expect(content).toHaveClass('duration-(--dur-fast)', 'ease-standard');
    expect(content.className).not.toMatch(/zoom-|slide-/);
  });
});
