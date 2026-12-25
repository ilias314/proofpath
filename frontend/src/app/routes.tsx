import type { RouteObject } from 'react-router'
import { EmptyState } from '../components/ui/EmptyState'
import { SettingsPage } from '../features/settings/SettingsPage'
import { AppLayout } from './AppLayout'

// The client routes must also be listed in the backend's SpaController.
export const routes: RouteObject[] = [
  {
    element: <AppLayout />,
    children: [
      {
        index: true,
        element: (
          <EmptyState
            title="Today"
            description="No plan yet. Daily plans are built from the postings you target."
          />
        ),
      },
      {
        path: 'gaps',
        element: (
          <EmptyState
            title="Gaps"
            description="No gaps to show. They appear once you have target postings."
          />
        ),
      },
      {
        path: 'postings',
        element: <EmptyState title="Postings" description="No postings yet." />,
      },
      {
        path: 'applications',
        element: <EmptyState title="Applications" description="No applications yet." />,
      },
      { path: 'profile', element: <EmptyState title="Profile" description="No profile yet." /> },
      { path: 'settings', element: <SettingsPage /> },
    ],
  },
]
