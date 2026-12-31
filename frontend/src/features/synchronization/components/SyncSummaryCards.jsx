import {
  Activity,
  CheckCircle2,
  Clock3,
  XCircle,
} from 'lucide-react'
import SkeletonBlock from '../../../components/ui/SkeletonBlock'

const summaryItems = [
  {
    key: 'total',
    label: 'Total syncs',
    icon: Activity,
    color: 'text-slate-600',
    iconBg: 'bg-slate-100',
  },
  {
    key: 'completed',
    label: 'Completed',
    icon: CheckCircle2,
    color: 'text-green-600',
    iconBg: 'bg-green-50',
  },
  {
    key: 'running',
    label: 'Running',
    icon: Clock3,
    color: 'text-blue-600',
    iconBg: 'bg-blue-50',
  },
  {
    key: 'failed',
    label: 'Failed',
    icon: XCircle,
    color: 'text-red-600',
    iconBg: 'bg-red-50',
  },
]

export default function SyncSummaryCards({ jobs = [], isLoading = false }) {
  const counts = {
    total: jobs.length,
    completed: jobs.filter((job) => job.status === 'COMPLETED').length,
    running: jobs.filter((job) => job.status === 'RUNNING').length,
    failed: jobs.filter((job) => job.status === 'FAILED').length,
  }

  return (
    <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
      {summaryItems.map(({ key, label, icon: Icon, color, iconBg }) => (
        <div
          key={key}
          className="pp-card p-5"
        >
          <div className="flex items-center justify-between">
            <p className="text-sm font-medium text-slate-500">{label}</p>
            <div className={`rounded-lg p-2 ${iconBg}`}>
              <Icon size={19} className={color} />
            </div>
          </div>

          <p className="pp-number mt-3 text-2xl font-bold text-slate-900">
            {isLoading ? <SkeletonBlock className="h-8 w-16" /> : counts[key]}
          </p>
        </div>
      ))}
    </div>
  )
}
