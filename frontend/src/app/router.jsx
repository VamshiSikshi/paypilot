import { lazy, Suspense } from 'react'
import { Routes, Route } from 'react-router-dom'

import AppLayout from '../components/layout/AppLayout'
import ProtectedRoute from '../features/auth/ProtectedRoute'
import SkeletonBlock from '../components/ui/SkeletonBlock'

// Lazy-loaded pages
const LoginPage = lazy(() => import('../features/auth/LoginPage'))
const RegisterPage = lazy(() => import('../features/auth/RegisterPage'))

const DashboardPage = lazy(() => import('../features/dashboard/DashboardPage'))
const PaymentsPage = lazy(() => import('../features/payments/PaymentsPage'))
const PaymentDetailsPage = lazy(() => import('../features/payments/PaymentDetailsPage'))

const IntegrationsPage = lazy(() => import('../features/integrations/IntegrationsPage'))
const SyncHistoryPage = lazy(() => import('../features/synchronization/SyncHistoryPage'))
const SettingsPage = lazy(() => import('../features/settings/SettingsPage'))
const AiInsightsPage = lazy(() => import('../features/ai/AiInsightsPage'))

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

function PageLoadingFallback() {
  return (
    <div className="pp-page" aria-label="Loading page">
      <SkeletonBlock className="h-8 w-48" />
      <SkeletonBlock className="h-36 w-full" />
      <SkeletonBlock className="h-64 w-full" />
    </div>
  )
}

export default function AppRouter() {
  return (
    <Suspense fallback={<PageLoadingFallback />}>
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

            <Route path="sync-history" element={<SyncHistoryPage />} />

            <Route path="settings" element={<SettingsPage />} />
            <Route path="ai-insights" element={<AiInsightsPage />} />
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
    </Suspense>
  )
}
