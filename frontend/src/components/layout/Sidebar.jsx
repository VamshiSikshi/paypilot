import { NavLink } from 'react-router-dom'
import {
  LayoutDashboard,
  CreditCard,
  Plug,
  RefreshCw,
  Settings,
  Wallet,
  ChevronLeft,
} from 'lucide-react'

const navigation = [
  { label: 'Overview', path: '/', icon: LayoutDashboard },
  { label: 'Payments', path: '/payments', icon: CreditCard },
  { label: 'Integrations', path: '/integrations', icon: Plug },
  { label: 'Sync History', path: '/sync-history', icon: RefreshCw },
  { label: 'Settings', path: '/settings', icon: Settings },
]

export default function Sidebar() {
  return (
    <aside className="flex min-h-screen w-64 shrink-0 flex-col border-r border-slate-200 bg-white">
      <div className="flex h-20 items-center gap-3 border-b border-slate-100 px-6">
        <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-blue-600 text-white">
          <Wallet size={22} />
        </div>
        <div>
          <h1 className="text-xl font-bold tracking-tight text-slate-900">
            PayPilot
          </h1>
          <p className="text-xs text-slate-500">Payment Intelligence</p>
        </div>
      </div>

      <nav className="flex-1 space-y-1 px-3 py-6">
        <p className="mb-3 px-3 text-xs font-semibold uppercase tracking-wider text-slate-400">
          Workspace
        </p>

        {navigation.map(({ label, path, icon: Icon }) => (
          <NavLink
            key={path}
            to={path}
            end={path === '/'}
            className={({ isActive }) =>
              `flex items-center gap-3 rounded-lg px-3 py-3 text-sm font-medium transition ${
                isActive
                  ? 'bg-blue-50 text-blue-700'
                  : 'text-slate-600 hover:bg-slate-50 hover:text-slate-900'
              }`
            }
          >
            <Icon size={19} />
            {label}
          </NavLink>
        ))}
      </nav>

      <div className="border-t border-slate-100 p-4">
        <div className="rounded-xl bg-slate-50 p-3">
          <p className="text-sm font-semibold text-slate-800">
            PayPilot MVP
          </p>
          <p className="mt-1 text-xs text-slate-500">
            Merchant workspace
          </p>
        </div>
      </div>
    </aside>
  )
}
