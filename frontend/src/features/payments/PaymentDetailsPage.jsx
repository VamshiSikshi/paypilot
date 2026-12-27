import { useNavigate, useParams } from 'react-router-dom'
import {
  ArrowLeft,
  RefreshCw,
  CreditCard,
  User,
  Calendar,
  Receipt,
} from 'lucide-react'
import { usePayment } from './usePayment'

const statusStyles = {
  CREATED: 'bg-gray-100 text-gray-700',
  AUTHORIZED: 'bg-blue-100 text-blue-700',
  CAPTURED: 'bg-green-100 text-green-700',
  FAILED: 'bg-red-100 text-red-700',
  REFUNDED: 'bg-purple-100 text-purple-700',
}

function formatAmount(amount, currency = 'INR') {
  if (amount == null) return '—'

  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency,
  }).format(amount)
}

function formatDate(value) {
  if (!value) return '—'

  return new Intl.DateTimeFormat('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(value))
}

function DetailItem({ label, value }) {
  return (
    <div className="space-y-1">
      <p className="text-xs font-medium uppercase tracking-wide text-gray-500">
        {label}
      </p>
      <p className="break-words text-sm font-medium text-gray-900">
        {value ?? '—'}
      </p>
    </div>
  )
}

export default function PaymentDetailsPage() {
  const { paymentId } = useParams()
  const navigate = useNavigate()

  const {
    data: payment,
    isLoading,
    isError,
    refetch,
    isFetching,
  } = usePayment(paymentId)

  if (isLoading) {
    return (
      <div className="rounded-xl border border-gray-200 bg-white p-12 text-center">
        <RefreshCw className="mx-auto animate-spin text-blue-600" size={24} />
        <p className="mt-3 text-sm text-gray-500">
          Loading payment details...
        </p>
      </div>
    )
  }

  if (isError || !payment) {
    return (
      <div className="rounded-xl border border-red-200 bg-white p-8 text-center">
        <h2 className="font-semibold text-gray-900">
          Unable to load payment
        </h2>
        <p className="mt-2 text-sm text-gray-500">
          The payment could not be found or the request failed.
        </p>

        <div className="mt-5 flex justify-center gap-3">
          <button
            onClick={() => navigate('/payments')}
            className="rounded-lg border border-gray-200 px-4 py-2 text-sm"
          >
            Back to payments
          </button>

          <button
            onClick={() => refetch()}
            className="rounded-lg bg-blue-600 px-4 py-2 text-sm text-white"
          >
            Retry
          </button>
        </div>
      </div>
    )
  }

  return (
    <div className="space-y-6">

      {/* Header */}
      <div>
        <button
          onClick={() => navigate('/payments')}
          className="mb-4 inline-flex items-center gap-2 text-sm text-gray-500 hover:text-blue-600"
        >
          <ArrowLeft size={16} />
          Back to payments
        </button>

        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <h1 className="text-2xl font-bold text-gray-900">
              Payment details
            </h1>
            <p className="mt-1 break-all text-sm text-gray-500">
              {payment.razorpayPaymentId}
            </p>
          </div>

          <button
            onClick={() => refetch()}
            disabled={isFetching}
            className="inline-flex items-center justify-center gap-2 rounded-lg border border-gray-200 bg-white px-4 py-2.5 text-sm text-gray-700 disabled:opacity-50"
          >
            <RefreshCw
              size={16}
              className={isFetching ? 'animate-spin' : ''}
            />
            Refresh
          </button>
        </div>
      </div>

      {/* Amount and status */}
      <div className="rounded-xl border border-gray-200 bg-white p-6">
        <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
          <div>
            <p className="text-sm text-gray-500">Payment amount</p>
            <h2 className="mt-2 text-3xl font-bold text-gray-900">
              {formatAmount(payment.amount, payment.currency)}
            </h2>
          </div>

          <span
            className={`w-fit rounded-full px-3 py-1.5 text-sm font-semibold ${
              statusStyles[payment.status] || 'bg-gray-100 text-gray-700'
            }`}
          >
            {payment.status}
          </span>
        </div>
      </div>

      {/* Payment information */}
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-2">

        <section className="rounded-xl border border-gray-200 bg-white p-6">
          <div className="mb-6 flex items-center gap-2">
            <CreditCard size={19} className="text-blue-600" />
            <h2 className="font-semibold text-gray-900">
              Transaction information
            </h2>
          </div>

          <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">
            <DetailItem label="Payment ID" value={payment.razorpayPaymentId} />
            <DetailItem label="Razorpay Order ID" value={payment.razorpayOrderId} />
            <DetailItem label="Payment method" value={payment.method} />
            <DetailItem label="Currency" value={payment.currency} />
            <DetailItem label="Fee" value={formatAmount(payment.fee, payment.currency)} />
            <DetailItem label="Tax" value={formatAmount(payment.tax, payment.currency)} />
            <DetailItem label="Refunded amount" value={formatAmount(payment.amountRefunded, payment.currency)} />
            <DetailItem label="Refund status" value={payment.refundStatus} />
            <DetailItem label="Captured" value={payment.captured == null ? '—' : payment.captured ? 'Yes' : 'No'} />
            <DetailItem label="International" value={payment.international == null ? '—' : payment.international ? 'Yes' : 'No'} />
          </div>
        </section>

        <section className="rounded-xl border border-gray-200 bg-white p-6">
          <div className="mb-6 flex items-center gap-2">
            <User size={19} className="text-blue-600" />
            <h2 className="font-semibold text-gray-900">
              Customer information
            </h2>
          </div>

          <div className="grid grid-cols-1 gap-5">
            <DetailItem label="Customer email" value={payment.customerEmail} />
            <DetailItem label="Customer contact" value={payment.customerContact} />
            <DetailItem label="Description" value={payment.description} />
          </div>
        </section>

        <section className="rounded-xl border border-gray-200 bg-white p-6 lg:col-span-2">
          <div className="mb-6 flex items-center gap-2">
            <Calendar size={19} className="text-blue-600" />
            <h2 className="font-semibold text-gray-900">
              Timeline
            </h2>
          </div>

          <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 lg:grid-cols-4">
            <DetailItem label="Created at" value={formatDate(payment.createdAt)} />
            <DetailItem label="Captured at" value={formatDate(payment.capturedAt)} />
            <DetailItem label="Last updated" value={formatDate(payment.updatedAt)} />
            <DetailItem label="Last synchronized" value={formatDate(payment.lastSyncedAt)} />
          </div>
        </section>

        {(payment.errorCode || payment.errorDescription || payment.errorReason) && (
          <section className="rounded-xl border border-red-200 bg-red-50 p-6 lg:col-span-2">
            <div className="mb-5 flex items-center gap-2">
              <Receipt size={19} className="text-red-600" />
              <h2 className="font-semibold text-red-800">
                Payment error information
              </h2>
            </div>

            <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">
              <DetailItem label="Error code" value={payment.errorCode} />
              <DetailItem label="Error description" value={payment.errorDescription} />
              <DetailItem label="Error source" value={payment.errorSource} />
              <DetailItem label="Error reason" value={payment.errorReason} />
            </div>
          </section>
        )}

        {payment.notes && (
          <section className="rounded-xl border border-gray-200 bg-white p-6 lg:col-span-2">
            <h2 className="mb-3 font-semibold text-gray-900">
              Payment notes
            </h2>
            <pre className="overflow-x-auto whitespace-pre-wrap break-words text-sm text-gray-600">
              {typeof payment.notes === 'string'
                ? payment.notes
                : JSON.stringify(payment.notes, null, 2)}
            </pre>
          </section>
        )}
      </div>
    </div>
  )
}
