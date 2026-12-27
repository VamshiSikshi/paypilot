import { useQuery } from '@tanstack/react-query'
import { UserRound, Building2, ShieldCheck } from 'lucide-react'
import { authService } from '../auth/authService'

function InfoRow({ label, value }) {
  return (
    <div className="flex flex-col gap-1 border-b border-slate-100 py-4 last:border-0 sm:flex-row sm:items-center sm:justify-between">
      <span className="text-sm text-slate-500">
        {label}
      </span>
      <span className="text-sm font-medium text-slate-900">
        {value ?? '—'}
      </span>
    </div>
  )
}

function SettingsSection({ icon: Icon, title, description, children }) {
  return (
    <section className="rounded-xl border border-slate-200 bg-white p-5">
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
    refetch,
  } = useQuery({
    queryKey: ['current-user'],
    queryFn: authService.getCurrentUser,
    staleTime: 5 * 60 * 1000,
    retry: 1,
  })

  if (isLoading) {
    return (
      <p className="text-sm text-slate-500">
        Loading account settings...
      </p>
    )
  }

  if (isError || !user) {
    return (
      <div className="rounded-xl border border-red-200 bg-red-50 p-5">
        <p className="font-medium text-red-800">
          Unable to load account information.
        </p>

        <button
          type="button"
          onClick={() => refetch()}
          className="mt-3 text-sm font-medium text-red-700 underline"
        >
          Try again
        </button>
      </div>
    )
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">
          Settings
        </h1>

        <p className="mt-1 text-sm text-slate-500">
          View your account and merchant workspace information.
        </p>
      </div>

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
