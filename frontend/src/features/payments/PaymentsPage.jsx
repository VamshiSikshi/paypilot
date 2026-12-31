import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import {
  Search,
  RefreshCw,
  ChevronLeft,
  ChevronRight,
  CreditCard,
  CalendarDays,
  SlidersHorizontal,
  ReceiptText,
  X,
  Wallet,
  ArrowUpRight,
  ArrowDownUp,
  CircleDollarSign,
  RotateCcw,
} from 'lucide-react'
import { usePayments } from './usePayments'

const PAGE_SIZE = 10

const STATUSES = [
  { value: '', label: 'All statuses' },
  { value: 'CREATED', label: 'Created' },
  { value: 'AUTHORIZED', label: 'Authorized' },
  { value: 'CAPTURED', label: 'Captured' },
  { value: 'FAILED', label: 'Failed' },
  { value: 'REFUNDED', label: 'Refunded' },
]

const STATUS_STYLES = {
  CREATED: 'bg-slate-100 text-slate-700 ring-slate-200',
  AUTHORIZED: 'bg-blue-50 text-blue-700 ring-blue-100',
  CAPTURED: 'bg-emerald-50 text-emerald-700 ring-emerald-100',
  FAILED: 'bg-red-50 text-red-700 ring-red-100',
  REFUNDED: 'bg-violet-50 text-violet-700 ring-violet-100',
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

function localDateBoundary(value, end = false) {
  if (!value) return undefined

  const [year, month, day] = value.split('-').map(Number)

  const date = end
    ? new Date(year, month - 1, day, 23, 59, 59, 999)
    : new Date(year, month - 1, day, 0, 0, 0, 0)

  return date.toISOString()
}

function StatusBadge({ status }) {
  const label = status
    ? status.charAt(0) + status.slice(1).toLowerCase()
    : 'Unknown'

  return (
    <span
      className={`inline-flex items-center gap-2 whitespace-nowrap rounded-full px-2.5 py-1 text-xs font-semibold ring-1 ring-inset ${
        STATUS_STYLES[status] || 'bg-slate-100 text-slate-600 ring-slate-200'
      }`}
    >
      <span className="h-1.5 w-1.5 rounded-full bg-current" />
      {label}
    </span>
  )
}

function MetricCard({ label, value, description, icon: Icon, tone }) {
  const tones = {
    blue: 'bg-blue-50 text-blue-600',
    emerald: 'bg-emerald-50 text-emerald-600',
  }

  return (
    <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm">
      <div className="flex items-start justify-between gap-4">
        <div className="min-w-0">
          <p className="text-sm font-medium text-slate-500">{label}</p>
          <p className="mt-2 text-3xl font-bold tracking-tight text-slate-900">
            {value}
          </p>
          <p className="mt-1.5 text-xs text-slate-400">{description}</p>
        </div>

        <div
          className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl ${
            tones[tone] || tones.blue
          }`}
        >
          <Icon size={21} strokeWidth={1.9} />
        </div>
      </div>
    </section>
  )
}

function EmptyState({ hasSearch, onClear }) {
  return (
    <div className="flex min-h-[290px] flex-col items-center justify-center px-5 py-12 text-center">
      <div className="flex h-14 w-14 items-center justify-center rounded-2xl bg-slate-100 text-slate-500">
        {hasSearch ? <Search size={23} /> : <ReceiptText size={23} />}
      </div>

      <h3 className="mt-5 text-base font-semibold text-slate-900">
        {hasSearch ? 'No matching transactions' : 'No transactions yet'}
      </h3>

      <p className="mt-2 max-w-sm text-sm leading-6 text-slate-500">
        {hasSearch
          ? 'We could not find a transaction matching your search. Try another payment ID or customer email.'
          : 'Your synchronized Razorpay payment records will appear here once payment data is available.'}
      </p>

      {hasSearch && (
        <button
          onClick={onClear}
          className="mt-4 inline-flex items-center gap-2 text-sm font-semibold text-blue-600 hover:text-blue-700"
        >
          <X size={15} />
          Clear search
        </button>
      )}
    </div>
  )
}

function LoadingState() {
  return (
    <div className="space-y-4 p-5">
      {Array.from({ length: 5 }).map((_, index) => (
        <div
          key={index}
          className="flex animate-pulse items-center gap-4 py-3"
        >
          <div className="h-9 w-32 rounded-lg bg-slate-100" />
          <div className="h-4 flex-1 rounded bg-slate-100" />
          <div className="h-4 w-24 rounded bg-slate-100" />
          <div className="h-6 w-20 rounded-full bg-slate-100" />
        </div>
      ))}
    </div>
  )
}

export default function PaymentsPage() {
  const [page, setPage] = useState(0)
  const [status, setStatus] = useState('')
  const [search, setSearch] = useState('')
  const [fromDate, setFromDate] = useState('')
  const [toDate, setToDate] = useState('')

  const filters = useMemo(
    () => ({
      page,
      size: PAGE_SIZE,
      status: status || undefined,
      from: localDateBoundary(fromDate),
      to: localDateBoundary(toDate, true),
    }),
    [page, status, fromDate, toDate],
  )

  const {
    data,
    isLoading,
    isError,
    error,
    refetch,
    isFetching,
  } = usePayments(filters)

  const payments = data?.content ?? []

  const filteredPayments = useMemo(() => {
    const term = search.trim().toLowerCase()

    if (!term) return payments

    return payments.filter((payment) =>
      [
        payment.razorpayPaymentId,
        payment.customerEmail,
        payment.method,
      ].some((value) => value?.toLowerCase().includes(term)),
    )
  }, [payments, search])

  const hasFilters = Boolean(status || fromDate || toDate || search)

  function clearFilters() {
    setPage(0)
    setStatus('')
    setSearch('')
    setFromDate('')
    setToDate('')
  }

  const totalElements = data?.totalElements ?? 0
  const totalPages = data?.totalPages ?? 0
  const firstItem = totalElements ? page * PAGE_SIZE + 1 : 0
  const lastItem = Math.min((page + 1) * PAGE_SIZE, totalElements)

  return (
    <div className="mx-auto w-full max-w-[1600px] space-y-6 px-5 py-6 sm:px-7 lg:px-10 2xl:px-12">

      {/* Header */}
      <header className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <div className="mb-2 flex items-center gap-2 text-xs">
            <span className="text-slate-400">Workspace</span>
            <span className="text-slate-300">/</span>
            <span className="font-semibold text-blue-600">Payments</span>
          </div>

          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Payments
          </h1>

          <p className="mt-1 text-sm text-slate-500">
            Monitor and manage your merchant transactions.
          </p>
        </div>

        <button
          onClick={() => refetch()}
          disabled={isFetching}
          className="inline-flex items-center justify-center gap-2 rounded-xl border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 shadow-sm transition hover:border-slate-300 hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50"
        >
          <RefreshCw
            size={16}
            className={isFetching ? 'animate-spin' : ''}
          />
          Refresh
        </button>
      </header>

      {/* Summary */}
      <section className="grid grid-cols-1 gap-4 sm:grid-cols-2">
        <MetricCard
          label="Total matching payments"
          value={isLoading ? '—' : totalElements.toLocaleString('en-IN')}
          description="Transactions matching backend filters"
          icon={CreditCard}
          tone="blue"
        />

        <MetricCard
          label="Transactions on this page"
          value={isLoading ? '—' : filteredPayments.length}
          description={`Page ${totalPages === 0 ? 0 : page + 1} of ${totalPages}`}
          icon={Wallet}
          tone="emerald"
        />
      </section>

      {/* Filters */}
      <section className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-sm">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2">
            <SlidersHorizontal size={17} className="text-slate-500" />
            <h2 className="text-sm font-semibold text-slate-800">
              Filters and search
            </h2>
          </div>

          {hasFilters && (
            <button
              onClick={clearFilters}
              className="inline-flex items-center gap-1.5 text-xs font-semibold text-blue-600 transition hover:text-blue-700"
            >
              <RotateCcw size={13} />
              Reset filters
            </button>
          )}
        </div>

        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 xl:grid-cols-4">
          <div className="relative">
            <Search
              size={17}
              className="absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400"
            />
            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Search payment ID or email"
              aria-label="Search current page"
              className="w-full rounded-xl border border-slate-200 bg-white py-3 pl-10 pr-3 text-sm outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
            />
          </div>

          <select
            value={status}
            onChange={(event) => {
              setStatus(event.target.value)
              setPage(0)
            }}
            aria-label="Filter by status"
            className="w-full rounded-xl border border-slate-200 bg-white px-3.5 py-3 text-sm text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
          >
            {STATUSES.map((item) => (
              <option key={item.value} value={item.value}>
                {item.label}
              </option>
            ))}
          </select>

          <div className="relative">
            <CalendarDays
              size={16}
              className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400"
            />
            <input
              type="date"
              value={fromDate}
              max={toDate || undefined}
              onChange={(event) => {
                setFromDate(event.target.value)
                setPage(0)
              }}
              aria-label="From date"
              className="w-full rounded-xl border border-slate-200 bg-white py-3 pl-10 pr-3 text-sm text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
            />
          </div>

          <div className="relative">
            <CalendarDays
              size={16}
              className="pointer-events-none absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400"
            />
            <input
              type="date"
              value={toDate}
              min={fromDate || undefined}
              onChange={(event) => {
                setToDate(event.target.value)
                setPage(0)
              }}
              aria-label="To date"
              className="w-full rounded-xl border border-slate-200 bg-white py-3 pl-10 pr-3 text-sm text-slate-700 outline-none transition focus:border-blue-500 focus:ring-2 focus:ring-blue-100"
            />
          </div>
        </div>

        <p className="mt-3 text-xs text-slate-400">
          Status and date filters are applied by the backend. Search checks the currently loaded page.
        </p>
      </section>

      {/* Error */}
      {isError && (
        <section className="rounded-2xl border border-red-200 bg-red-50 p-5">
          <h3 className="text-sm font-semibold text-red-800">
            {error?.response?.status === 429
              ? 'Rate limit reached'
              : 'Unable to load payments'}
          </h3>
          <p className="mt-1 text-sm text-red-700">
            {error?.userMessage ||
              error?.response?.data?.message ||
              error?.message ||
              'An unexpected error occurred.'}
          </p>
          <button
            onClick={() => refetch()}
            disabled={isFetching}
            className="mt-4 rounded-lg bg-red-600 px-4 py-2.5 text-sm font-semibold text-white transition hover:bg-red-700 disabled:cursor-not-allowed disabled:opacity-50"
          >
            Try again
          </button>
        </section>
      )}

      {/* Transaction history */}
      {!isError && (
        <section className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-sm">

          <div className="flex flex-col justify-between gap-2 border-b border-slate-100 px-5 py-4 sm:flex-row sm:items-center">
            <div>
              <h2 className="text-base font-semibold text-slate-900">
                Transaction history
              </h2>
              <p className="mt-1 text-xs text-slate-500">
                Synchronized Razorpay payment records
              </p>
            </div>

            <div className="inline-flex items-center gap-2 text-xs font-medium text-slate-400">
              <ArrowDownUp size={14} />
              Newest transactions first
            </div>
          </div>

          {isLoading ? (
            <LoadingState />
          ) : filteredPayments.length === 0 ? (
            <EmptyState
              hasSearch={payments.length > 0 && Boolean(search.trim())}
              onClear={() => setSearch('')}
            />
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full min-w-[900px] text-left">
                <thead className="bg-slate-50/80">
                  <tr>
                    {[
                      'Payment',
                      'Customer',
                      'Amount',
                      'Method',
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
                  {filteredPayments.map((payment) => (
                    <tr
                      key={payment.id}
                      className="transition-colors hover:bg-slate-50/70"
                    >
                      <td className="px-5 py-4">
                        <Link
                          to={`/payments/${payment.id}`}
                          className="text-sm font-semibold text-slate-800 transition hover:text-blue-600"
                        >
                          {payment.razorpayPaymentId || `#${payment.id}`}
                        </Link>
                        <p className="mt-1 text-xs text-slate-400">
                          Record #{payment.id}
                        </p>
                      </td>

                      <td className="max-w-[220px] truncate px-5 py-4 text-sm text-slate-600">
                        {payment.customerEmail || '—'}
                      </td>

                      <td className="whitespace-nowrap px-5 py-4 text-sm font-semibold text-slate-900">
                        {formatAmount(payment.amount, payment.currency)}
                      </td>

                      <td className="px-5 py-4 text-sm capitalize text-slate-600">
                        {payment.method || '—'}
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

          {/* Pagination */}
          {!isLoading && data && (
            <footer className="flex flex-col justify-between gap-3 border-t border-slate-100 px-5 py-4 sm:flex-row sm:items-center">
              <p className="text-xs text-slate-500">
                Showing{' '}
                <span className="font-semibold text-slate-800">
                  {firstItem}–{lastItem}
                </span>{' '}
                of{' '}
                <span className="font-semibold text-slate-800">
                  {totalElements}
                </span>{' '}
                payments
              </p>

              <div className="flex items-center gap-3">
                <button
                  onClick={() => setPage((current) => Math.max(0, current - 1))}
                  disabled={page === 0 || isFetching}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-600 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                >
                  <ChevronLeft size={14} />
                  Previous
                </button>

                <span className="min-w-12 text-center text-xs font-medium text-slate-500">
                  {totalPages === 0 ? 0 : page + 1} / {totalPages}
                </span>

                <button
                  onClick={() => setPage((current) => current + 1)}
                  disabled={Boolean(data.last) || isFetching}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 px-3 py-2 text-xs font-semibold text-slate-600 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
                >
                  Next
                  <ChevronRight size={14} />
                </button>
              </div>
            </footer>
          )}
        </section>
      )}
    </div>
  )
}
