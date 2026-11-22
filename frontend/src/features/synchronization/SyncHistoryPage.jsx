import { AlertCircle, RefreshCw } from 'lucide-react'
import { useSyncJobs } from './hooks/useSyncJobs'
import SyncSummaryCards from './components/SyncSummaryCards'
import SyncHistoryTable from './components/SyncHistoryTable'

export default function SyncHistoryPage() {
  const {
    data,
    isLoading,
    isError,
    error,
    refetch,
    isFetching,
  } = useSyncJobs()

  const jobs = Array.isArray(data) ? data : []

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">
          Sync History
        </h1>
        <p className="mt-1 text-sm text-slate-500 dark:text-slate-400">
          Monitor your payment data synchronization activity.
        </p>
      </div>

      {isError && (
        <div className="flex items-start gap-3 rounded-xl border border-red-200 bg-red-50 p-4 dark:border-red-900/50 dark:bg-red-950/30">
          <AlertCircle className="mt-0.5 h-5 w-5 shrink-0 text-red-600" />
          <div className="flex-1">
            <p className="font-medium text-red-800 dark:text-red-300">
              Unable to load synchronization history
            </p>
            <p className="mt-1 text-sm text-red-700 dark:text-red-400">
              {error?.response?.data?.message ||
                'Something went wrong while fetching sync jobs.'}
            </p>
          </div>
          <button
            type="button"
            onClick={() => refetch()}
            className="inline-flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium text-red-700 hover:bg-red-100 dark:text-red-300 dark:hover:bg-red-900/40"
          >
            <RefreshCw className="h-4 w-4" />
            Retry
          </button>
        </div>
      )}

      {!isError && (
        <>
          <SyncSummaryCards jobs={jobs} />

          <SyncHistoryTable
            jobs={jobs}
            isLoading={isLoading}
            onRefresh={() => refetch()}
            isRefreshing={isFetching && !isLoading}
          />
        </>
      )}
    </div>
  )
}
