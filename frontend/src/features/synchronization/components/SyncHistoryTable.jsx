import { RefreshCw } from 'lucide-react'
import SyncStatusBadge from './SyncStatusBadge'

function formatDateTime(value) {
  if (!value) return '—'

  return new Intl.DateTimeFormat('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(value))
}

function formatDuration(startedAt, completedAt) {
  if (!startedAt || !completedAt) return '—'

  const duration = new Date(completedAt) - new Date(startedAt)

  if (Number.isNaN(duration) || duration < 0) return '—'

  const seconds = Math.floor(duration / 1000)

  if (seconds < 60) return `${seconds}s`

  const minutes = Math.floor(seconds / 60)
  const remainingSeconds = seconds % 60

  return `${minutes}m ${remainingSeconds}s`
}

export default function SyncHistoryTable({ jobs = [], isLoading, onRefresh, isRefreshing }) {
  if (isLoading) {
    return (
      <div className="rounded-xl border border-slate-200 bg-white p-8 text-center dark:border-slate-800 dark:bg-slate-900">
        <p className="text-sm text-slate-500">Loading synchronization history...</p>
      </div>
    )
  }

  if (jobs.length === 0) {
    return (
      <div className="rounded-xl border border-slate-200 bg-white p-10 text-center dark:border-slate-800 dark:bg-slate-900">
        <RefreshCw className="mx-auto mb-3 h-8 w-8 text-slate-400" />
        <h3 className="font-semibold text-slate-900 dark:text-white">
          No synchronization history
        </h3>
        <p className="mt-1 text-sm text-slate-500">
          Your synchronization activities will appear here.
        </p>
        <button type="button" onClick={onRefresh} disabled={isRefreshing} className="mt-4 text-sm font-medium text-blue-600 disabled:opacity-50">
          {isRefreshing ? 'Refreshing...' : 'Refresh history'}
        </button>
      </div>
    )
  }

  return (
    <div className="overflow-hidden rounded-xl border border-slate-200 bg-white dark:border-slate-800 dark:bg-slate-900">
      <div className="flex items-center justify-between border-b border-slate-200 px-5 py-4 dark:border-slate-800">
        <div>
          <h2 className="font-semibold text-slate-900 dark:text-white">
            Synchronization activity
          </h2>
          <p className="mt-1 text-sm text-slate-500">
            Recent synchronization jobs
          </p>
        </div>

        <button
          type="button"
          onClick={onRefresh}
          disabled={isRefreshing}
          className="inline-flex items-center gap-2 rounded-lg border border-slate-200 px-3 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50 dark:border-slate-700 dark:text-slate-300 dark:hover:bg-slate-800"
        >
          <RefreshCw className={`h-4 w-4 ${isRefreshing ? 'animate-spin' : ''}`} />
          Refresh
        </button>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full min-w-[1000px] text-left text-sm">
          <thead className="bg-slate-50 text-xs uppercase tracking-wide text-slate-500 dark:bg-slate-800/60">
            <tr>
              <th className="px-5 py-3 font-medium">Job ID</th>
              <th className="px-5 py-3 font-medium">Resource</th>
              <th className="px-5 py-3 font-medium">Trigger</th>
              <th className="px-5 py-3 font-medium">Status</th>
              <th className="px-5 py-3 font-medium">Started</th>
              <th className="px-5 py-3 font-medium">Duration</th>
              <th className="px-5 py-3 text-right font-medium">Processed</th>
              <th className="px-5 py-3 text-right font-medium">Created</th>
              <th className="px-5 py-3 text-right font-medium">Updated</th>
              <th className="px-5 py-3 font-medium">Details</th>
            </tr>
          </thead>

          <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
            {jobs.map((job) => (
              <tr
                key={job.id}
                className="transition hover:bg-slate-50 dark:hover:bg-slate-800/40"
              >
                <td className="whitespace-nowrap px-5 py-4 font-medium text-slate-900 dark:text-white">
                  #{job.id}
                </td>

                <td className="whitespace-nowrap px-5 py-4 text-slate-600 dark:text-slate-300">
                  {job.resourceType || '—'}
                </td>

                <td className="whitespace-nowrap px-5 py-4 text-slate-600 dark:text-slate-300">
                  {job.triggerType || '—'}
                </td>

                <td className="whitespace-nowrap px-5 py-4">
                  <SyncStatusBadge status={job.status} />
                </td>

                <td className="whitespace-nowrap px-5 py-4 text-slate-600 dark:text-slate-300">
                  {formatDateTime(job.startedAt || job.createdAt)}
                </td>

                <td className="whitespace-nowrap px-5 py-4 text-slate-600 dark:text-slate-300">
                  {formatDuration(job.startedAt, job.completedAt)}
                </td>

                <td className="px-5 py-4 text-right tabular-nums text-slate-600 dark:text-slate-300">
                  {job.recordsProcessed ?? 0}
                </td>

                <td className="px-5 py-4 text-right tabular-nums text-slate-600 dark:text-slate-300">
                  {job.recordsCreated ?? 0}
                </td>

                <td className="px-5 py-4 text-right tabular-nums text-slate-600 dark:text-slate-300">
                  {job.recordsUpdated ?? 0}
                </td>
                <td className="max-w-xs px-5 py-4 text-red-700">
                  {job.status === 'FAILED' ? job.errorMessage || 'Synchronization failed' : ''}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  )
}
