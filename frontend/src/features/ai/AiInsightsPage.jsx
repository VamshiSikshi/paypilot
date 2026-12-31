import { Link } from 'react-router-dom'
import PageHeader from '../../components/ui/PageHeader'
import CopilotCard from './components/CopilotCard'

export default function AiInsightsPage() {
  return (
    <div className="pp-page">
      <PageHeader title="AI Insights" description="A home for explainable merchant insights when the backend service is connected." />
      <CopilotCard />
      <section className="pp-card p-6">
        <h2 className="font-semibold text-slate-900">Available today</h2>
        <p className="mt-1 text-sm text-slate-600">Review live payment totals, transaction history, and synchronization activity while AI insights are being set up.</p>
        <div className="mt-4 flex flex-wrap gap-4 text-sm font-semibold text-blue-700">
          <Link to="/">View overview</Link>
          <Link to="/payments">View payments</Link>
          <Link to="/sync-history">View sync history</Link>
        </div>
      </section>
    </div>
  )
}
