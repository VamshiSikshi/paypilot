import { useState } from 'react'
import { Outlet } from 'react-router-dom'
import { X } from 'lucide-react'
import Sidebar from './Sidebar'
import Topbar from './Topbar'

export default function AppLayout() {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)

  return (
    <div className="min-h-screen bg-[var(--pp-canvas)]">
      <div className="hidden lg:fixed lg:inset-y-0 lg:flex">
        <Sidebar />
      </div>

      {mobileMenuOpen && (
        <div className="fixed inset-0 z-50 lg:hidden">
          <button
            className="absolute inset-0 bg-slate-950/40"
            onClick={() => setMobileMenuOpen(false)}
            aria-label="Close navigation overlay"
          />

          <div className="relative h-full w-72 max-w-[85vw]">
            <button
              onClick={() => setMobileMenuOpen(false)}
              className="absolute right-3 top-5 z-10 rounded-lg p-2 text-slate-500"
              aria-label="Close navigation"
            >
              <X size={20} />
            </button>
            <Sidebar />
          </div>
        </div>
      )}

      <div className="lg:pl-64">
        <Topbar onMenuClick={() => setMobileMenuOpen(true)} />

        <main className="min-h-[calc(100vh-5rem)] p-4 sm:p-6 lg:p-8">
          <div className="mx-auto max-w-[1600px]">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  )
}
