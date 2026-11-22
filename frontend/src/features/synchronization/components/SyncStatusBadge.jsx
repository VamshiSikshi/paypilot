const statusStyles = {
  PENDING: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  RUNNING: 'bg-blue-50 text-blue-700 ring-blue-600/20',
  COMPLETED: 'bg-green-50 text-green-700 ring-green-600/20',
  FAILED: 'bg-red-50 text-red-700 ring-red-600/20',
}

export default function SyncStatusBadge({ status }) {
  const normalizedStatus = status?.toUpperCase()
  const styles =
    statusStyles[normalizedStatus] ||
    'bg-slate-100 text-slate-600 ring-slate-500/20'

  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${styles}`}
    >
      {normalizedStatus || 'UNKNOWN'}
    </span>
  )
}
