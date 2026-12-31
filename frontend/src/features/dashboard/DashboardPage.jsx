import { RefreshCw, LayoutDashboard } from 'lucide-react'

import { useDashboardOverview } from './useDashboardOverview'
import { useQuery } from '@tanstack/react-query'
import { dashboardService } from './dashboardService'
import DashboardMetricCards from './DashboardMetricCards'
import PaymentStatusChart from './PaymentStatusChart'
import RecentTransactions from './RecentTransactions'
import PageHeader from '../../components/ui/PageHeader'
import ErrorCard from '../../components/ui/ErrorCard'
import SkeletonBlock from '../../components/ui/SkeletonBlock'
import AuditBadge from '../ai/components/AuditBadge'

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
    <div className="pp-page">

      {/* Header */}
      <PageHeader title="Overview" description="Monitor your payment performance and transaction activity." action={
        <button type="button"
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
      } />

      {/* Error */}
            {isError ? (
              <ErrorCard title="Unable to load overview" error={error} onRetry={() => refetch()} retrying={isFetching} />
            ) : (
        <>
          {/* KPI Cards */}
          <DashboardMetricCards
            summary={summary}
            isLoading={isLoading}
          />

          <section className="pp-card p-5" aria-label="Payment analytics summary">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="text-base font-semibold text-slate-900">Payment analytics summary</h2>
              {aiSummary.data?.source && <AuditBadge source={aiSummary.data.source} />}
            </div>
            {aiSummary.isLoading ? (
              <SkeletonBlock className="mt-3 h-12 w-full" label="Loading payment summary" />
            ) : aiSummary.isError ? (
              <div className="mt-3"><ErrorCard title="Unable to load summary" error={aiSummary.error} onRetry={() => aiSummary.refetch()} retrying={aiSummary.isFetching} /></div>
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
                <SkeletonBlock className="my-8 h-24 w-full" label="Loading payment activity" />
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
