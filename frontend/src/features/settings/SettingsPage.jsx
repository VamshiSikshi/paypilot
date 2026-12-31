import { useQuery } from '@tanstack/react-query'
import { UserRound, Building2, ShieldCheck } from 'lucide-react'
import { authService } from '../auth/authService'
import PageHeader from '../../components/ui/PageHeader'
import ErrorCard from '../../components/ui/ErrorCard'
import SkeletonBlock from '../../components/ui/SkeletonBlock'

function InfoRow({ label, value }) {
  return (
    <div className="flex flex-col gap-1 border-b border-slate-100 py-4 last:border-0 sm:flex-row sm:items-center sm:justify-between">
      <span className="text-sm text-slate-500">
        {label}
      </span>
      <span className="pp-number break-all text-sm font-medium text-slate-900">
        {value ?? '—'}
      </span>
    </div>
  )
}

function SettingsSection({ icon: Icon, title, description, children }) {
  return (
    <section className="pp-card p-5">
      <div className="mb-3 flex items-start gap-3">
        <div className="rounded-lg bg-blue-50 p-2">
          <Icon className="h-5 w-5 text-blue-600" />
        </div>

        <div>
          <h2 className="font-semibold text-slate-900">
            {title}
          </h2>
          <p className="mt-1 text-sm text-slate-500">
            {description}
          </p>
        </div>
      </div>

      {children}
    </section>
  )
}

export default function SettingsPage() {
  const {
    data: user,
    isLoading,
    isError,
    error,
    refetch,
    isFetching,
  } = useQuery({
    queryKey: ['current-user'],
    queryFn: authService.getCurrentUser,
    staleTime: 5 * 60 * 1000,
    retry: 1,
  })

  if (isLoading) {
    return <div className="pp-page" aria-label="Loading settings"><PageHeader title="Settings" /><SkeletonBlock className="h-56 w-full" /><SkeletonBlock className="h-44 w-full" /></div>
  }

  if (isError || !user) {
    return <div className="pp-page"><PageHeader title="Settings" /><ErrorCard title="Unable to load account information" error={error} onRetry={() => refetch()} retrying={isFetching} /></div>
  }

  return (
    <div className="pp-page">
      <PageHeader title="Settings" description="View your account and merchant workspace information." />

      <SettingsSection
        icon={UserRound}
        title="Account information"
        description="Your authenticated PayPilot account details."
      >
        <InfoRow label="Display name" value={user.displayName} />
        <InfoRow label="Email address" value={user.email} />
        <InfoRow label="User ID" value={user.id} />
        <InfoRow label="Account status" value={user.status} />
      </SettingsSection>

      <SettingsSection
        icon={Building2}
        title="Merchant workspace"
        description="Information about your merchant workspace."
      >
        <InfoRow label="Merchant ID" value={user.merchantId} />
        <InfoRow label="Workspace role" value={user.role} />
      </SettingsSection>

      <SettingsSection
        icon={ShieldCheck}
        title="Security"
        description="Your current account access status."
      >
        <InfoRow label="Authentication" value="JWT session" />
        <InfoRow label="Account access" value={user.status} />

        <p className="pt-3 text-xs text-slate-500">
          Password changes and active-session management are not currently
          available in this MVP.
        </p>
      </SettingsSection>
    </div>
  )
}
