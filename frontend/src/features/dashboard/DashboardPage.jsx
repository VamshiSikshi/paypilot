import { RefreshCw, LayoutDashboard } from 'lucide-react'

import { useDashboardOverview } from './useDashboardOverview'
import { useQuery } from '@tanstack/react-query'
import { dashboardService } from './dashboardService'
import DashboardMetricCards from './DashboardMetricCards'
import PaymentStatusChart from './PaymentStatusChart'
import RecentTransactions from './RecentTransactions'

export default function DashboardPage() {
  const {
    data,
    isLoading,
    isError,
    error,
    refetch,
    isFetching,
  } = useDashboardOverview()

  const aiSummary = useQuery({
    queryKey: ['dashboard', 'analyticsSummary'],
    queryFn: dashboardService.getAnalyticsSummary,
    staleTime: 30 * 1000,
    retry: (failureCount, queryError) =>
      queryError?.response?.status !== 429 && failureCount < 1,
  })

  const summary = data?.paymentSummary
  const statusBreakdown = data?.statusBreakdown ?? []
  const recentPayments = data?.recentPayments ?? []

  return (
    <div className="mx-auto w-full max-w-[1600px] space-y-6 px-5 py-6 sm:px-7 lg:px-10 2xl:px-12">

      {/* Header */}
      <header className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <div className="mb-2 flex items-center gap-2 text-xs">
            <span className="text-slate-400">Workspace</span>
            <span className="text-slate-300">/</span>
            <span className="font-semibold text-blue-600">
              Overview
            </span>
          </div>

          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Dashboard Overview
          </h1>

          <p className="mt-1 text-sm text-slate-500">
            Monitor your payment performance and transaction activity.
          </p>
        </div>

        <button
          onClick={() => { refetch(); aiSummary.refetch() }}
          disabled={isFetching}
          className="inline-flex items-center justify-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 shadow-sm transition hover:border-slate-300 hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50"
        >
          <RefreshCw
            size={16}
            className={isFetching ? 'animate-spin' : ''}
          />
          Refresh
        </button>
      </header>

      {/* Error */}
            {isError ? (
              <section className="rounded-2xl border border-red-200 bg-red-50 p-5">
                <h2 className="text-sm font-semibold text-red-800">
                  {error?.response?.status === 429
                    ? 'Rate limit reached'
                    : 'Unable to load dashboard'}
                </h2>

                <p className="mt-1 text-sm text-red-700">
                  {error?.userMessage ||
                    error?.response?.data?.message ||
                    error?.message ||
                    'An unexpected error occurred.'}
                </p>

                <button
                  onClick={() => refetch()}
                  disabled={isFetching}
                  className="mt-4 rounded-lg bg-red-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  Try again
                </button>
              </section>
            ) : (
        <>
          {/* KPI Cards */}
          <DashboardMetricCards
            summary={summary}
            isLoading={isLoading}
          />

          <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm" aria-label="Payment analytics summary">
            <h2 className="text-base font-semibold text-slate-900">Payment analytics summary</h2>
            {aiSummary.isLoading ? (
              <p className="mt-2 text-sm text-slate-500">Loading summary…</p>
            ) : aiSummary.isError ? (
              <div className="mt-2 text-sm text-red-700">
                <p>{aiSummary.error?.userMessage || aiSummary.error?.response?.data?.message || 'Unable to load summary.'}</p>
                <button className="mt-2 font-semibold underline" onClick={() => aiSummary.refetch()} disabled={aiSummary.isFetching}>Try again</button>
              </div>
            ) : (
              <p className="mt-2 text-sm text-slate-700">{aiSummary.data?.summary}</p>
            )}
            {aiSummary.data?.source === 'FALLBACK' && (
              <p className="mt-2 text-xs text-slate-500">Summary generated from available payment and sync totals.</p>
            )}
          </section>

          {/* Payment Analytics */}
          <section className="grid grid-cols-1 gap-5 xl:grid-cols-5">
            <div className="xl:col-span-2">
              <PaymentStatusChart
                statusBreakdown={statusBreakdown}
                isLoading={isLoading}
              />
            </div>

            <div className="flex flex-col justify-between rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm xl:col-span-3">
              <div>
                <div className="flex items-center gap-2">
                  <LayoutDashboard
                    size={18}
                    className="text-blue-600"
                  />
                  <h2 className="text-base font-semibold text-slate-900">
                    Payment Activity
                  </h2>
                </div>

                <p className="mt-1 text-xs text-slate-500">
                  Current merchant payment summary
                </p>
              </div>

              {isLoading ? (
                <div className="my-8 h-24 animate-pulse rounded-xl bg-slate-100" />
              ) : (
                <div className="my-8 grid grid-cols-2 gap-5">
                  <div>
                    <p className="text-xs text-slate-500">
                      Successful payments
                    </p>
                    <p className="mt-2 text-2xl font-bold text-emerald-600">
                      {(summary?.successfulPayments ?? 0).toLocaleString('en-IN')}
                    </p>
                  </div>

                  <div>
                    <p className="text-xs text-slate-500">
                      Failed payments
                    </p>
                    <p className="mt-2 text-2xl font-bold text-red-600">
                      {(summary?.failedPayments ?? 0).toLocaleString('en-IN')}
                    </p>
                  </div>

                  <div>
                    <p className="text-xs text-slate-500">
                      Total transactions
                    </p>
                    <p className="mt-2 text-2xl font-bold text-slate-900">
                      {(summary?.totalPayments ?? 0).toLocaleString('en-IN')}
                    </p>
                  </div>

                  <div>
                    <p className="text-xs text-slate-500">
                      Captured volume
                    </p>
                    <p className="mt-2 text-2xl font-bold text-blue-600">
                      {new Intl.NumberFormat('en-IN', {
                        style: 'currency',
                        currency: 'INR',
                        maximumFractionDigits: 2,
                      }).format(summary?.totalPaymentVolume ?? 0)}
                    </p>
                  </div>
                </div>
              )}

              <p className="border-t border-slate-100 pt-4 text-xs text-slate-400">
                Figures reflect synchronized payment records available for this merchant.
              </p>
            </div>
          </section>

          {/* Recent Transactions */}
          <RecentTransactions
            payments={recentPayments}
            isLoading={isLoading}
          />
        </>
      )}
    </div>
  )
}
