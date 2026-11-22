import { Routes, Route } from 'react-router-dom'

import AppLayout from '../components/layout/AppLayout'
import LoginPage from '../features/auth/LoginPage'
import ProtectedRoute from '../features/auth/ProtectedRoute'
import RegisterPage from '../features/auth/RegisterPage'

import PaymentsPage from '../features/payments/PaymentsPage'
import PaymentDetailsPage from '../features/payments/PaymentDetailsPage'

import IntegrationsPage from '../features/integrations/IntegrationsPage'
import SyncHistoryPage from '../features/synchronization/SyncHistoryPage'
import SettingsPage from '../features/settings/SettingsPage'
import DashboardPage from '../features/dashboard/DashboardPage'

function PagePlaceholder({ title, description }) {
  return (
    <section>
      <h1 className="text-2xl font-bold tracking-tight text-slate-900">
        {title}
      </h1>

      <p className="mt-2 text-sm text-slate-500">
        {description}
      </p>

      <div className="mt-8 rounded-xl border border-dashed border-slate-300 bg-white p-10 text-center">
        <p className="font-medium text-slate-700">
          {title} module
        </p>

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
      {/* Public routes */}
      <Route path="/login" element={<LoginPage />} />
      <Route path="/register" element={<RegisterPage />} />

      {/* Protected application routes */}
      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route index element={<DashboardPage />} />

          <Route path="payments" element={<PaymentsPage />} />

          <Route
            path="payments/:paymentId"
            element={<PaymentDetailsPage />}
          />

          <Route path="integrations" element={<IntegrationsPage />} />

          <Route
            path="sync-history"
            element={
                <SyncHistoryPage/>
            }
          />

          <Route path="settings" element={<SettingsPage />} />

        </Route>
      </Route>

      {/* Fallback */}
      <Route
        path="*"
        element={
          <PagePlaceholder
            title="Page not found"
            description="The requested page does not exist."
          />
        }
      />
    </Routes>
  )
}
