import { Routes, Route } from 'react-router-dom'
import AppLayout from '../components/layout/AppLayout'
import LoginPage from '../features/auth/LoginPage'
import ProtectedRoute from '../features/auth/ProtectedRoute'
import RegisterPage from '../features/auth/RegisterPage'

function PagePlaceholder({ title, description }) {
  return (
    <section>
      <h1 className="text-2xl font-bold tracking-tight text-slate-900">
        {title}
      </h1>
      <p className="mt-2 text-sm text-slate-500">{description}</p>

      <div className="mt-8 rounded-xl border border-dashed border-slate-300 bg-white p-10 text-center">
        <p className="font-medium text-slate-700">{title} module</p>
        <p className="mt-2 text-sm text-slate-500">
          This module will be implemented with verified backend data.
        </p>
      </div>
    </section>
  )
}

export default function AppRouter() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route
            index
            element={
              <PagePlaceholder
                title="Overview"
                description="Monitor your merchant payment activity."
              />
            }
          />

          <Route
            path="payments"
            element={<PagePlaceholder title="Payments" description="Search and inspect your payment transactions." />}
          />

          <Route
            path="integrations"
            element={<PagePlaceholder title="Integrations" description="Manage your Razorpay connection." />}
          />

          <Route
            path="sync-history"
            element={<PagePlaceholder title="Sync History" description="Review payment synchronization activity." />}
          />

          <Route
            path="settings"
            element={<PagePlaceholder title="Settings" description="Manage your merchant workspace settings." />}
          />
        </Route>
      </Route>

      <Route path="*" element={<PagePlaceholder title="Page not found" description="The requested page does not exist." />} />
    </Routes>
  )
}
