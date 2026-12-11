import { lazyPage } from '@/routes/lazyPage';
import { PAGE_TRAIL } from '@/routes/trails';
const BroadcastWizard = lazyPage(() => import('@/features/broadcasts/pages/BroadcastWizard'), 'BroadcastWizard');
const InvitationWaveListPage = lazyPage(() => import('@/features/notifications/invitation-waves/pages/InvitationWaveListPage'), 'InvitationWaveListPage');
const InvitationWaveCreatePage = lazyPage(() => import('@/features/notifications/invitation-waves/pages/InvitationWaveCreatePage'), 'InvitationWaveCreatePage');
const InvitationWavePreviewPage = lazyPage(() => import('@/features/notifications/invitation-waves/pages/InvitationWavePreviewPage'), 'InvitationWavePreviewPage');
const InvitationWaveDetailPage = lazyPage(() => import('@/features/notifications/invitation-waves/pages/InvitationWaveDetailPage'), 'InvitationWaveDetailPage');

const INVITATION_ROLES = ['administrativo', 'director'];

export const routes = {
  public: [],
  shared: [],
  role: [
    { roles: ['administrativo', 'director'], path: 'comunicaciones/nuevo', trail: [['Comunicaciones', 'comunicaciones'], ['Nueva comunicación']], element: <BroadcastWizard /> },
    { roles: INVITATION_ROLES, path: 'invitaciones', trail: [['Invitaciones']], element: <InvitationWaveListPage /> },
    { roles: INVITATION_ROLES, path: 'invitaciones/nueva', trail: PAGE_TRAIL, element: <InvitationWaveCreatePage /> },
    { roles: INVITATION_ROLES, path: 'invitaciones/:waveId', trail: PAGE_TRAIL, element: <InvitationWaveDetailPage /> },
    { roles: INVITATION_ROLES, path: 'invitaciones/:waveId/vista-previa', trail: PAGE_TRAIL, element: <InvitationWavePreviewPage /> },
  ],
};
