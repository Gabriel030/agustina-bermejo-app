import { useEffect, useState } from 'react';
import { apiFetch } from '@/api/client';

export function useRegistrationInstitution() {
  const [institutionId, setInstitutionId] = useState(null);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    apiFetch('/institutions')
      .then((institutions) => {
        if (institutions?.length) {
          setInstitutionId(institutions[0].id);
        } else {
          setFailed(true);
        }
      })
      .catch(() => setFailed(true));
  }, []);

  return { institutionId, failed };
}
