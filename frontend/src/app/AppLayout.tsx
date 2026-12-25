import { Link, NavLink, Outlet } from 'react-router'

// Path data for 24 px outline icons.
const items = [
  { to: '/', label: 'Home', icon: 'M4 11 12 4l8 7v9h-5v-6H9v6H4z' },
  { to: '/postings', label: 'Postings', icon: 'M6 3h9l4 4v14H6zM9 11h7M9 15h7' },
  { to: '/gaps', label: 'Gaps', icon: 'M4 20V10M10 20V4M16 20v-7M2 20h20' },
  { to: '/profile', label: 'My skills', icon: 'M4 12l5 5L20 6' },
  { to: '/settings', label: 'Settings', icon: 'M4 7h10M18 7h2M4 17h2M10 17h10M14 4v6M6 14v6' },
]

/** A black rail on wide screens, a bottom bar below the md breakpoint. */
export function AppLayout() {
  return (
    <div className="mx-auto min-h-dvh max-w-6xl md:grid md:grid-cols-[12rem_minmax(0,1fr)]">
      <header className="fixed inset-x-0 bottom-0 z-10 border-t border-border bg-rail md:border-t-0 md:border-r md:sticky md:inset-x-auto md:top-0 md:bottom-auto md:h-dvh md:p-4">
        <Link
          to="/"
          className="mb-6 hidden px-3 pt-2 font-display text-2xl font-bold text-surface md:block dark:text-text"
        >
          <span className="rounded-sm bg-mark px-1 text-ink">Proof</span>
          <span className="text-railtext">path</span>
        </Link>
        <nav aria-label="Main">
          <ul className="flex justify-around md:flex-col md:gap-1">
            {items.map((item) => (
              <li key={item.to}>
                <NavLink
                  to={item.to}
                  end={item.to === '/'}
                  className={({ isActive }) =>
                    `flex min-h-14 flex-col items-center justify-center gap-0.5 rounded-lg px-2 text-xs md:min-h-11 md:flex-row md:justify-start md:gap-3 md:px-3 md:text-base ${isActive ? 'font-semibold text-mark' : 'text-railtext hover:bg-railtext/10'}`
                  }
                >
                  <svg
                    aria-hidden="true"
                    viewBox="0 0 24 24"
                    className="size-5"
                    fill="none"
                    stroke="currentColor"
                    strokeWidth="2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  >
                    <path d={item.icon} />
                  </svg>
                  {item.label}
                </NavLink>
              </li>
            ))}
          </ul>
        </nav>
      </header>
      <main className="w-full px-4 pt-6 pb-24 md:px-6 md:py-8">
        <Outlet />
      </main>
    </div>
  )
}
