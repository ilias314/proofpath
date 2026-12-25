import { useState } from 'react'
import { NavLink, Outlet } from 'react-router'

const items = [
  { to: '/', label: 'Today' },
  { to: '/gaps', label: 'Gaps' },
  { to: '/postings', label: 'Postings' },
  { to: '/applications', label: 'Applications' },
  { to: '/profile', label: 'Profile' },
  { to: '/settings', label: 'Settings' },
]

/** A left sidebar on wide screens, a bottom bar below the md breakpoint. */
export function AppLayout() {
  const [collapsed, setCollapsed] = useState(false)

  return (
    <div className="flex min-h-dvh flex-col md:flex-row">
      <aside
        className={`fixed inset-x-0 bottom-0 z-10 border-t border-border bg-surface md:static md:border-t-0 md:border-r md:p-3 ${collapsed ? 'md:w-16' : 'md:w-52'}`}
      >
        <div className="mb-4 hidden items-center justify-between md:flex">
          {!collapsed && <span className="px-2 font-semibold">Proofpath</span>}
          <button
            type="button"
            className="size-10 rounded-md text-muted"
            aria-expanded={!collapsed}
            aria-label={collapsed ? 'Expand sidebar' : 'Collapse sidebar'}
            onClick={() => {
              setCollapsed(!collapsed)
            }}
          >
            {collapsed ? '»' : '«'}
          </button>
        </div>
        <nav aria-label="Main">
          <ul className="flex justify-between overflow-x-auto md:flex-col md:gap-1">
            {items.map((item) => (
              <li key={item.to}>
                <NavLink
                  to={item.to}
                  end={item.to === '/'}
                  title={item.label}
                  className={({ isActive }) =>
                    `flex min-h-12 items-center justify-center px-1.5 text-xs md:min-h-10 md:justify-start md:rounded-md md:px-2 md:text-sm ${isActive ? 'font-semibold text-accent md:bg-bg' : 'text-muted'}`
                  }
                >
                  {collapsed ? (
                    <>
                      <span className="md:hidden">{item.label}</span>
                      <span className="hidden w-full text-center md:inline" aria-hidden="true">
                        {item.label.charAt(0)}
                      </span>
                      <span className="sr-only max-md:hidden">{item.label}</span>
                    </>
                  ) : (
                    item.label
                  )}
                </NavLink>
              </li>
            ))}
          </ul>
        </nav>
      </aside>
      <main className="flex-1 p-6 pb-20 md:p-10">
        <Outlet />
      </main>
    </div>
  )
}
