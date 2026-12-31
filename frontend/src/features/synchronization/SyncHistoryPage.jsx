import { RefreshCw } from 'lucide-react'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useSyncJobs } from './hooks/useSyncJobs'
import { syncService } from './syncService'
import SyncSummaryCards from './components/SyncSummaryCards'
import SyncHistoryTable from './components/SyncHistoryTable'
import PageHeader from '../../components/ui/PageHeader'
import ErrorCard from '../../components/ui/ErrorCard'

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
  const syncError = syncMutation.error?.userMessage ||
    syncMutation.error?.response?.data?.message ||
    syncMutation.error?.message

  return (
    <div className="pp-page">
      <PageHeader title="Sync History" description="Monitor your payment data synchronization activity." />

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

      {isError && <ErrorCard title="Unable to load synchronization history" error={error} onRetry={() => refetch()} retrying={isFetching} />}

      {!isError && (
        <>
          <SyncSummaryCards jobs={jobs} isLoading={isLoading} />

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
