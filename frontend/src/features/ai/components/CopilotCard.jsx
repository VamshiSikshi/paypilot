import { Sparkles } from 'lucide-react'
import AuditBadge from './AuditBadge'

export default function CopilotCard({ title = 'Merchant copilot', insight, source }) {
  return (
    <section className="pp-card p-6" aria-label={title}>
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div className="flex items-center gap-3">
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-50 text-indigo-700"><Sparkles size={20} /></span>
          <div>
            <h2 className="font-semibold text-slate-900">{title}</h2>
            <p className="text-xs text-slate-500">Evidence and source labels stay with each insight.</p>
          </div>
        </div>
        <AuditBadge source={source} />
      </div>
      {insight ? (
        <p className="mt-5 text-sm leading-6 text-slate-700">{insight}</p>
      ) : (
        <div className="mt-5 rounded-xl border border-dashed border-slate-200 bg-slate-50 p-5">
          <p className="font-medium text-slate-800">No AI insights available</p>
          <p className="mt-1 text-sm text-slate-500">The insights service is not connected. Verified payment data remains available in Overview and Payments.</p>
        </div>
      )}
    </section>
  )
}
