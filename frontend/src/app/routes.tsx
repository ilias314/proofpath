import type { RouteObject } from 'react-router'
import { GapsPage } from '../features/gaps/GapsPage'
import { HomePage } from '../features/home/HomePage'
import { PostingPage } from '../features/postings/PostingPage'
import { PostingsPage } from '../features/postings/PostingsPage'
import { SettingsPage } from '../features/settings/SettingsPage'
import { SkillsPage } from '../features/skills/SkillsPage'
import { AppLayout } from './AppLayout'

// The client routes must also be listed in the backend's SpaController.
export const routes: RouteObject[] = [
  {
    element: <AppLayout />,
    children: [
      { index: true, element: <HomePage /> },
      { path: 'gaps', element: <GapsPage /> },
      { path: 'postings', element: <PostingsPage /> },
      { path: 'postings/:id', element: <PostingPage /> },
      { path: 'profile', element: <SkillsPage /> },
      { path: 'settings', element: <SettingsPage /> },
    ],
  },
]
