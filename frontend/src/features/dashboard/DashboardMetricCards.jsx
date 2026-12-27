import {
  CreditCard,
  CheckCircle2,
  XCircle,
  Wallet,
} from 'lucide-react'

function formatCurrency(amount) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(amount ?? 0)
}

function MetricCard({ label, value, description, icon: Icon, tone }) {
  const tones = {
    blue: 'bg-blue-50 text-blue-600',
    emerald: 'bg-emerald-50 text-emerald-600',
    red: 'bg-red-50 text-red-600',
    violet: 'bg-violet-50 text-violet-600',
  }

  return (
    <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm">
      <div className="flex items-start justify-between gap-4">
        <div className="min-w-0">
          <p className="text-sm font-medium text-slate-500">
            {label}
          </p>

          <p className="mt-2 break-words text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
            {value}
          </p>

          <p className="mt-1.5 text-xs text-slate-400">
            {description}
          </p>
        </div>

        <div
          className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl ${
            tones[tone]
          }`}
        >
          <Icon size={21} strokeWidth={1.9} />
        </div>
      </div>
    </section>
  )
}

function MetricSkeleton() {
  return (
    <section className="animate-pulse rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex justify-between">
        <div className="space-y-3">
          <div className="h-4 w-28 rounded bg-slate-100" />
          <div className="h-8 w-36 rounded bg-slate-100" />
          <div className="h-3 w-32 rounded bg-slate-100" />
        </div>

        <div className="h-11 w-11 rounded-xl bg-slate-100" />
      </div>
    </section>
  )
}

export default function DashboardMetricCards({
  summary,
  isLoading,
}) {
  if (isLoading) {
    return (
      <section className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
        {Array.from({ length: 4 }).map((_, index) => (
          <MetricSkeleton key={index} />
        ))}
      </section>
    )
  }

  const metrics = [
    {
      label: 'Total Payments',
      value: (summary?.totalPayments ?? 0).toLocaleString('en-IN'),
      description: 'All recorded transactions',
      icon: CreditCard,
      tone: 'blue',
    },
    {
      label: 'Successful Payments',
      value: (summary?.successfulPayments ?? 0).toLocaleString('en-IN'),
      description: 'Captured transactions',
      icon: CheckCircle2,
      tone: 'emerald',
    },
    {
      label: 'Failed Payments',
      value: (summary?.failedPayments ?? 0).toLocaleString('en-IN'),
      description: 'Failed transactions',
      icon: XCircle,
      tone: 'red',
    },
    {
      label: 'Payment Volume',
      value: formatCurrency(summary?.totalPaymentVolume),
      description: 'Total captured payment value',
      icon: Wallet,
      tone: 'violet',
    },
  ]

  return (
    <section className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
      {metrics.map((metric) => (
        <MetricCard key={metric.label} {...metric} />
      ))}
    </section>
  )
}