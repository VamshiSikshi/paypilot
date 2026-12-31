import {
  PieChart,
  Pie,
  Cell,
  ResponsiveContainer,
  Tooltip,
} from 'recharts'
import SkeletonBlock from '../../components/ui/SkeletonBlock'

const STATUS_CONFIG = {
  CREATED: {
    label: 'Created',
    color: '#94a3b8',
  },
  AUTHORIZED: {
    label: 'Authorized',
    color: '#3b82f6',
  },
  CAPTURED: {
    label: 'Captured',
    color: '#10b981',
  },
  FAILED: {
    label: 'Failed',
    color: '#ef4444',
  },
  REFUNDED: {
    label: 'Refunded',
    color: '#8b5cf6',
  },
}

function CustomTooltip({ active, payload }) {
  if (!active || !payload?.length) return null

  const item = payload[0].payload

  return (
    <div className="rounded-xl border border-slate-200 bg-white px-4 py-3 shadow-lg">
      <p className="text-sm font-semibold text-slate-800">
        {item.label}
      </p>
      <p className="mt-1 text-sm text-slate-600">
        {item.count.toLocaleString('en-IN')} payments
      </p>
    </div>
  )
}

export default function PaymentStatusChart({
  statusBreakdown = [],
  isLoading,
}) {
  const chartData = statusBreakdown.map((item) => ({
    status: item.status,
    label: STATUS_CONFIG[item.status]?.label ?? item.status,
    count: item.count,
    color: STATUS_CONFIG[item.status]?.color ?? '#64748b',
  }))

  const totalPayments = chartData.reduce(
    (total, item) => total + item.count,
    0,
  )

  return (
    <section className="pp-card p-5">
      <div className="mb-5">
        <h2 className="text-base font-semibold text-slate-900">
          Payment Status Breakdown
        </h2>
        <p className="mt-1 text-xs text-slate-500">
          Distribution of recorded payment transactions
        </p>
      </div>

      {isLoading ? (
        <div className="flex h-[280px] items-center justify-center">
          <SkeletonBlock className="h-48 w-48 rounded-full" label="Loading payment status chart" />
        </div>
      ) : totalPayments === 0 ? (
        <div className="flex h-[280px] flex-col items-center justify-center text-center">
          <div className="flex h-12 w-12 items-center justify-center rounded-xl bg-slate-100 text-slate-400">
            <span className="text-xl">%</span>
          </div>

          <p className="mt-4 text-sm font-semibold text-slate-800">
            No payment data available
          </p>

          <p className="mt-1 max-w-xs text-xs leading-5 text-slate-500">
            Payment status distribution will appear after your first successful synchronization.
          </p>
        </div>
      ) : (
        <>
          <div className="relative h-[260px]">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={chartData.filter((item) => item.count > 0)}
                  dataKey="count"
                  nameKey="label"
                  cx="50%"
                  cy="50%"
                  innerRadius={65}
                  outerRadius={95}
                  paddingAngle={3}
                  stroke="none"
                >
                  {chartData
                    .filter((item) => item.count > 0)
                    .map((item) => (
                      <Cell
                        key={item.status}
                        fill={item.color}
                      />
                    ))}
                </Pie>

                <Tooltip content={<CustomTooltip />} />
              </PieChart>
            </ResponsiveContainer>

            <div className="pointer-events-none absolute inset-0 flex flex-col items-center justify-center">
              <span className="text-3xl font-bold text-slate-900">
                {totalPayments.toLocaleString('en-IN')}
              </span>
              <span className="mt-1 text-xs text-slate-500">
                Total payments
              </span>
            </div>
          </div>

          <div className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-3">
            {chartData.map((item) => (
              <div
                key={item.status}
                className="flex items-center gap-2"
              >
                <span
                  className="h-2.5 w-2.5 shrink-0 rounded-full"
                  style={{ backgroundColor: item.color }}
                />

                <span className="truncate text-xs text-slate-600">
                  {item.label}
                </span>

                <span className="ml-auto text-xs font-semibold text-slate-800">
                  {item.count}
                </span>
              </div>
            ))}
          </div>
        </>
      )}
    </section>
  )
}
