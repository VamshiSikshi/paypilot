import { Link } from 'react-router-dom'
import { ArrowUpRight, ReceiptText } from 'lucide-react'

const STATUS_STYLES = {
  CREATED: 'bg-slate-100 text-slate-700',
  AUTHORIZED: 'bg-blue-50 text-blue-700',
  CAPTURED: 'bg-emerald-50 text-emerald-700',
  FAILED: 'bg-red-50 text-red-700',
  REFUNDED: 'bg-violet-50 text-violet-700',
}

function formatAmount(amount, currency = 'INR') {
  if (amount == null) return '—'

  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency,
    maximumFractionDigits: 2,
  }).format(amount)
}

function formatDate(value) {
  if (!value) return '—'

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) return '—'

  return new Intl.DateTimeFormat('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(date)
}

function StatusBadge({ status }) {
  const label = status
    ? status.charAt(0) + status.slice(1).toLowerCase()
    : 'Unknown'

  return (
    <span
      className={`inline-flex whitespace-nowrap rounded-full px-2.5 py-1 text-xs font-semibold ${
        STATUS_STYLES[status] || 'bg-slate-100 text-slate-600'
      }`}
    >
      {label}
    </span>
  )
}

function LoadingState() {
  return (
    <div className="animate-pulse space-y-5 p-5">
      {Array.from({ length: 4 }).map((_, index) => (
        <div key={index} className="flex items-center gap-4">
          <div className="h-9 flex-1 rounded bg-slate-100" />
          <div className="h-5 w-20 rounded bg-slate-100" />
          <div className="h-5 w-20 rounded bg-slate-100" />
        </div>
      ))}
    </div>
  )
}

export default function RecentTransactions({
  payments = [],
  isLoading,
}) {
  return (
    <section className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-sm">
      <div className="flex flex-col justify-between gap-3 border-b border-slate-100 px-5 py-4 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-base font-semibold text-slate-900">
            Recent Transactions
          </h2>
          <p className="mt-1 text-xs text-slate-500">
            Your five latest synchronized payments
          </p>
        </div>

        <Link
          to="/payments"
          className="inline-flex items-center gap-1 text-sm font-semibold text-blue-600 transition hover:text-blue-700"
        >
          View all payments
          <ArrowUpRight size={15} />
        </Link>
      </div>

      {isLoading ? (
        <LoadingState />
      ) : payments.length === 0 ? (
        <div className="flex min-h-[240px] flex-col items-center justify-center px-5 py-10 text-center">
          <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-slate-100 text-slate-500">
            <ReceiptText size={23} />
          </div>

          <h3 className="mt-4 text-sm font-semibold text-slate-900">
            No transactions yet
          </h3>

          <p className="mt-2 max-w-sm text-xs leading-5 text-slate-500">
            Your synchronized Razorpay payment records will appear here.
          </p>

          <Link
            to="/integrations"
            className="mt-4 text-sm font-semibold text-blue-600 hover:text-blue-700"
          >
            View integrations
          </Link>
        </div>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full min-w-[720px] text-left">
            <thead className="bg-slate-50/80">
              <tr>
                {[
                  'Payment ID',
                  'Customer',
                  'Amount',
                  'Status',
                  'Created at',
                  '',
                ].map((heading, index) => (
                  <th
                    key={index}
                    className="whitespace-nowrap px-5 py-3.5 text-[11px] font-semibold uppercase tracking-wider text-slate-500"
                  >
                    {heading}
                  </th>
                ))}
              </tr>
            </thead>

            <tbody className="divide-y divide-slate-100">
              {payments.map((payment) => (
                <tr
                  key={payment.id}
                  className="transition-colors hover:bg-slate-50/70"
                >
                  <td className="px-5 py-4">
                    <Link
                      to={`/payments/${payment.id}`}
                      className="text-sm font-semibold text-slate-800 hover:text-blue-600"
                    >
                      {payment.razorpayPaymentId || `#${payment.id}`}
                    </Link>
                  </td>

                  <td className="max-w-[200px] truncate px-5 py-4 text-sm text-slate-600">
                    {payment.customerEmail || '—'}
                  </td>

                  <td className="whitespace-nowrap px-5 py-4 text-sm font-semibold text-slate-900">
                    {formatAmount(payment.amount, payment.currency)}
                  </td>

                  <td className="px-5 py-4">
                    <StatusBadge status={payment.status} />
                  </td>

                  <td className="whitespace-nowrap px-5 py-4 text-sm text-slate-500">
                    {formatDate(payment.createdAt)}
                  </td>

                  <td className="px-5 py-4 text-right">
                    <Link
                      to={`/payments/${payment.id}`}
                      aria-label={`View payment ${payment.id}`}
                      className="inline-flex h-8 w-8 items-center justify-center rounded-lg text-slate-400 transition hover:bg-blue-50 hover:text-blue-600"
                    >
                      <ArrowUpRight size={17} />
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}