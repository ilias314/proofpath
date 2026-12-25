import type { RouteObject } from 'react-router'
import { EmptyState } from '../components/ui/EmptyState'
import { GapsPage } from '../features/gaps/GapsPage'
import { PostingPage } from '../features/postings/PostingPage'
import { PostingsPage } from '../features/postings/PostingsPage'
import { ProfilePage } from '../features/profile/ProfilePage'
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
            action={{ to: '/postings', label: 'Add a posting' }}
          />
        ),
      },
      { path: 'gaps', element: <GapsPage /> },
      { path: 'postings', element: <PostingsPage /> },
      { path: 'postings/:id', element: <PostingPage /> },
      {
        path: 'applications',
        element: <EmptyState title="Applications" description="No applications yet." />,
      },
      { path: 'profile', element: <ProfilePage /> },
      { path: 'settings', element: <SettingsPage /> },
    ],
  },
]
