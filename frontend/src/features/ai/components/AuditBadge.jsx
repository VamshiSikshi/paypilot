const labels = {
  AI_SERVICE: 'AI generated',
  FALLBACK: 'Rule based summary',
}

export default function AuditBadge({ source }) {
  return (
    <span className="inline-flex items-center rounded-full border border-slate-200 bg-slate-50 px-2.5 py-1 text-xs font-semibold text-slate-600">
      {labels[source] || 'Source unavailable'}
    </span>
  )
}
