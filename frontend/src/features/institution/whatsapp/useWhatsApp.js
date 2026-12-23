import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { apiFetch } from '@/api/client';
import { AUDIT_FETCH_SIZE, INSTITUTE_SETTINGS_AUDIT_KEY } from '@/features/billing';
import { DAILY_LIMIT_AUDIT_ACTION } from './whatsAppApi';

export { AUDIT_FETCH_SIZE };

export const WHATSAPP_SETTING_KEY = ['whatsapp-api', 'setting'];
export const WHATSAPP_TEMPLATES_KEY = ['whatsapp-api', 'templates'];
export const WHATSAPP_LIMIT_AUDIT_KEY = ['whatsapp-api', 'limit-audit'];
const WHATSAPP_URL = '/institute-settings/notifications/whatsapp';

export function useWhatsAppSetting() {
  return useQuery({ queryKey: WHATSAPP_SETTING_KEY, queryFn: () => apiFetch(WHATSAPP_URL), retry: false });
}

export function useWhatsAppTemplateMappings() {
  return useQuery({ queryKey: WHATSAPP_TEMPLATES_KEY, queryFn: () => apiFetch(`${WHATSAPP_URL}/templates`), retry: false });
}

export function useWhatsAppAudit() {
  return useQuery({
    queryKey: INSTITUTE_SETTINGS_AUDIT_KEY,
    queryFn: () => apiFetch(`/institute-settings/audit?page=0&size=${AUDIT_FETCH_SIZE}`),
    retry: false,
    placeholderData: keepPreviousData,
  });
}

export function useWhatsAppLimitAudit() {
  return useQuery({
    queryKey: WHATSAPP_LIMIT_AUDIT_KEY,
    queryFn: () => apiFetch(`/audit-log?action=${DAILY_LIMIT_AUDIT_ACTION}&page=0&size=${AUDIT_FETCH_SIZE}`),
    retry: false,
  });
}

export function useChangeWhatsAppSetting() {
  const queryClient = useQueryClient();
  return useMutation({
    meta: { handlesOwnError: true },
    mutationFn: (request) => apiFetch(WHATSAPP_URL, { method: 'PUT', body: JSON.stringify(request) }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: WHATSAPP_SETTING_KEY });
      queryClient.invalidateQueries({ queryKey: INSTITUTE_SETTINGS_AUDIT_KEY });
    },
  });
}

export function useChangeWhatsAppDailyLimit() {
  const queryClient = useQueryClient();
  return useMutation({
    meta: { handlesOwnError: true },
    mutationFn: (request) => apiFetch(`${WHATSAPP_URL}/daily-limit`, { method: 'PUT', body: JSON.stringify(request) }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: WHATSAPP_SETTING_KEY });
      queryClient.invalidateQueries({ queryKey: WHATSAPP_LIMIT_AUDIT_KEY });
    },
  });
}
