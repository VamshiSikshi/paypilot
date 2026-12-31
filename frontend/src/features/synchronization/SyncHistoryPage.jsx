import { AlertCircle, RefreshCw } from 'lucide-react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useSyncJobs } from './hooks/useSyncJobs'
import { syncService } from './syncService'
import SyncSummaryCards from './components/SyncSummaryCards'
import SyncHistoryTable from './components/SyncHistoryTable'

export default function SyncHistoryPage() {
  const queryClient = useQueryClient()
  const {
    data,
    isLoading,
    isError,
    error,
    refetch,
    isFetching,
  } = useSyncJobs()

  const jobs = Array.isArray(data) ? data : []
  const hasActiveSync = jobs.some((job) =>
    job.resourceType === 'PAYMENTS' &&
    (job.status === 'PENDING' || job.status === 'RUNNING')
  )
  const latestPaymentJob = jobs.find((job) => job.resourceType === 'PAYMENTS')
  const syncMutation = useMutation({
    mutationFn: syncService.startPaymentSync,
    onSettled: () => queryClient.invalidateQueries({ queryKey: ['sync-jobs'] }),
  })
  const syncError = syncMutation.error?.response?.data?.message ||
    syncMutation.error?.message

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

      {!isError && (
        <div className="flex flex-wrap items-center gap-3">
          <button
            type="button"
            onClick={() => syncMutation.mutate()}
            disabled={syncMutation.isPending || hasActiveSync}
            className="inline-flex items-center gap-2 rounded-lg bg-blue-600 px-4 py-2 text-sm font-medium text-white hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
          >
            <RefreshCw className={`h-4 w-4 ${syncMutation.isPending ? 'animate-spin' : ''}`} />
            {syncMutation.isPending ? 'Synchronizing...' : latestPaymentJob?.status === 'FAILED' ? 'Retry payment sync' : 'Sync payments'}
          </button>
          {hasActiveSync && <p className="text-sm text-blue-700">Payment sync in progress.</p>}
        </div>
      )}

      {syncMutation.isError && (
        <p role="alert" className="text-sm text-red-700">
          {syncError || 'Unable to start payment synchronization.'}
        </p>
      )}
      {!syncMutation.isPending && syncMutation.data?.status === 'FAILED' && (
        <p role="alert" className="text-sm text-red-700">
          {syncMutation.data.message || 'Payment synchronization failed. You can retry.'}
        </p>
      )}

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
            disabled={isFetching}
            className="inline-flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium text-red-700 hover:bg-red-100 dark:text-red-300 dark:hover:bg-red-900/40"
          >
            <RefreshCw className="h-4 w-4" />
            {isFetching ? 'Retrying...' : 'Retry'}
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
