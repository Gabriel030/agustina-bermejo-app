import { describe, expect, it } from 'vitest';
import { render, screen } from '@testing-library/react';
import { PlanPrecheckPanel } from '@/features/academic-structure/components/PlanPrecheckPanel';

const precheck = {
  planId: 3,
  previousPlanId: null,
  blocked: false,
  missingCredits: 0,
  availableCredits: 0,
  requiredCredits: null,
  totalsDefined: false,
  warnings: [],
};

describe('PlanPrecheckPanel', () => {
  it('given a career that uses credits, when the precheck passes, then the credits notice is shown', () => {
    render(<PlanPrecheckPanel precheck={{ ...precheck, usesCredits: true, totalsDefined: true, availableCredits: 60, requiredCredits: 60 }} />);

    expect(screen.getByText('Los créditos alcanzan')).toBeInTheDocument();
  });

  it('given a career without credits, when the precheck passes, then no credits notice is shown', () => {
    render(<PlanPrecheckPanel precheck={{ ...precheck, usesCredits: false }} />);

    expect(screen.queryByText('Los créditos alcanzan')).not.toBeInTheDocument();
    expect(screen.getByText('Sin advertencias.')).toBeInTheDocument();
  });
});
