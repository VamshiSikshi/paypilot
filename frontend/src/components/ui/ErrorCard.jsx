import { AlertCircle, RefreshCw } from 'lucide-react'

export default function ErrorCard({ title, error, onRetry, retrying = false }) {
  const message = error?.userMessage || error?.response?.data?.message || error?.message

  return (
    <section role="alert" className="pp-card flex flex-col gap-4 p-5 sm:flex-row sm:items-start">
      <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-rose-50 text-rose-700">
        <AlertCircle size={20} />
      </span>
      <div className="min-w-0 flex-1">
        <h2 className="font-semibold text-slate-900">{error?.response?.status === 429 ? 'Rate limit reached' : title}</h2>
        <p className="mt-1 text-sm text-slate-600">{message || 'Please try again.'}</p>
      </div>
      {onRetry && (
        <button type="button" onClick={onRetry} disabled={retrying} className="inline-flex items-center justify-center gap-2 rounded-lg border border-slate-200 px-3 py-2 text-sm font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-50">
          <RefreshCw size={15} className={retrying ? 'animate-spin' : ''} />
          {retrying ? 'Retrying...' : 'Try again'}
        </button>
      )}
    </section>
  )
}
