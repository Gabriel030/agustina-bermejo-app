import { useNavigate } from 'react-router-dom';
import { Pencil } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { useActiveRole } from '@/hooks/useActiveRole';

const RESUME_LABELS = {
  DRAFT: 'Continuar armado',
  REJECTED: 'Corregir y reenviar',
};

export function ResumeCycleButton({ cycle, ...buttonProps }) {
  const navigate = useNavigate();
  const { roleBase } = useActiveRole();
  const label = RESUME_LABELS[cycle.status];
  if (!label || (roleBase === 'director' && !cycle.courseId)) return null;

  return (
    <Button
      {...buttonProps}
      variant="outline"
      size="sm"
      onClick={() => navigate(`/oferta-academica/nuevo-ciclo?cicloId=${cycle.id}`)}
    >
      <Pencil className="mr-1.5 h-3.5 w-3.5" />
      {label}
    </Button>
  );
}
