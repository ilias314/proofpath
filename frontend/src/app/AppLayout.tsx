import { Link, NavLink, Outlet } from 'react-router'

const items = [
  { to: '/', label: 'Today' },
  { to: '/gaps', label: 'Gaps' },
  { to: '/postings', label: 'Postings' },
  { to: '/applications', label: 'Applications' },
  { to: '/profile', label: 'Profile' },
  { to: '/settings', label: 'Settings' },
]

const frosted = 'border-border/60 bg-bg/75 backdrop-blur-xl backdrop-saturate-150'

/** A frosted top bar on wide screens, a bottom bar below the md breakpoint. */
export function AppLayout() {
  return (
    <div className="min-h-dvh">
      <header
        className={`fixed inset-x-0 bottom-0 z-10 border-t md:sticky md:top-0 md:bottom-auto md:border-t-0 md:border-b ${frosted}`}
      >
        <div className="mx-auto flex max-w-5xl items-center justify-between md:h-13 md:px-6">
          <Link to="/" className="hidden font-semibold tracking-tight md:block">
            Proofpath
          </Link>
          <nav aria-label="Main" className="w-full md:w-auto">
            <ul className="flex justify-between overflow-x-auto md:gap-1">
              {items.map((item) => (
                <li key={item.to}>
                  <NavLink
                    to={item.to}
                    end={item.to === '/'}
                    className={({ isActive }) =>
                      `flex min-h-12 items-center px-1.5 text-xs md:min-h-10 md:px-3 md:text-sm ${isActive ? 'font-medium text-text' : 'text-muted hover:text-text'}`
                    }
                  >
                    {item.label}
                  </NavLink>
                </li>
              ))}
            </ul>
          </nav>
        </div>
      </header>
      <main className="mx-auto max-w-5xl px-5 pt-10 pb-28 md:px-6 md:pt-20 md:pb-24">
        <Outlet />
      </main>
    </div>
  )
}
