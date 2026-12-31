import { useEffect, useState } from 'react'
import { PlugZap, RefreshCw } from 'lucide-react'
import { useRazorpayConnection } from '../hooks/useRazorpayConnection'
import { useRazorpayAuthorization } from '../hooks/useRazorpayAuthorization'
import { normalizeScopes } from './normalizeScopes'
import ErrorCard from '../../../components/ui/ErrorCard'
import SkeletonBlock from '../../../components/ui/SkeletonBlock'
import {
  authorizationErrorMessage,
  isFixtureRazorpayAccount,
  isOAuthClientSetupError,
  startRazorpayAuthorization,
} from './razorpayAuthorization'

function formatDate(value) {
  if (!value) return 'Not available'

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) {
    return 'Not available'
  }

  return date.toLocaleString('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short',
  })
}

export default function RazorpayConnectionCard() {
  const authorization = useRazorpayAuthorization()
  const [authorizationIssue, setAuthorizationIssue] = useState(null)
  const [currentTime, setCurrentTime] = useState(() => Date.now())

  useEffect(() => {
    const interval = window.setInterval(() => setCurrentTime(Date.now()), 60_000)
    return () => window.clearInterval(interval)
  }, [])

  const {
    data: connection,
    isLoading,
    isError,
    error,
    refetch,
    isFetching,
  } = useRazorpayConnection()

  const handleConnect = async () => {
    setAuthorizationIssue(null)

    try {
      await startRazorpayAuthorization(
        () => authorization.mutateAsync(),
        (url) => window.location.assign(url),
      )
    } catch (error) {
      setAuthorizationIssue({
        message: authorizationErrorMessage(error),
        setup: isOAuthClientSetupError(error),
      })
    }
  }

  if (isLoading) {
    return (
      <section className="pp-card space-y-4 p-6" aria-label="Loading Razorpay connection">
        <div className="space-y-4">
          <SkeletonBlock className="h-5 w-48" />
          <SkeletonBlock className="h-4 w-32" />
          <SkeletonBlock className="h-20 w-full" />
        </div>
      </section>
    )
  }

  if (isError) {
    return <ErrorCard title="Unable to load Razorpay connection" error={error} onRetry={() => refetch()} retrying={isFetching} />
  }

  const tokenExpired = connection?.tokenExpiresAt &&
    new Date(connection.tokenExpiresAt).getTime() <= currentTime
  const connectionStatus = tokenExpired ? 'EXPIRED' : connection?.status
  const isConnected = connectionStatus === 'CONNECTED'
  const needsAuthorization = connection && !isConnected
  const scopes = normalizeScopes(connection?.grantedScopes)

  return (
    <section className="pp-card p-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-start">
        <div>
          <h2 className="text-lg font-semibold text-slate-900">
            Razorpay connection
          </h2>

          <p className="mt-1 text-sm text-slate-500">
            Manage your merchant payment gateway connection.
          </p>
        </div>

        <span
          className={`inline-flex w-fit items-center rounded-full px-3 py-1 text-xs font-semibold ${
            isConnected
              ? 'bg-green-50 text-green-700'
              : 'bg-amber-50 text-amber-700'
          }`}
        >
          {connectionStatus ?? 'DISCONNECTED'}
        </span>
      </div>

      <div className="mt-5 flex flex-wrap items-center gap-3">
        <button
          type="button"
          onClick={handleConnect}
          disabled={authorization.isPending}
          className="inline-flex items-center justify-center gap-2 rounded-lg bg-blue-600 px-4 py-2.5 text-sm font-medium text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-50"
        >
          <PlugZap size={16} />
          {authorization.isPending
            ? 'Connecting...'
            : connection ? 'Reconnect Razorpay' : 'Connect Razorpay'}
        </button>
        <button
          type="button"
          onClick={() => refetch()}
          disabled={isFetching}
          className="inline-flex items-center justify-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50"
        >
          <RefreshCw
            size={16}
            className={isFetching ? 'animate-spin' : ''}
          />
          Refresh status
        </button>
      </div>
      {authorizationIssue && (
        authorizationIssue.setup ? (
          <div role="status" className="mt-4 rounded-xl border border-blue-200 bg-blue-50 p-4">
            <p className="font-semibold text-blue-900">Razorpay OAuth setup needed</p>
            <p className="mt-1 text-sm text-blue-800">The Razorpay OAuth client ID is not configured on the server. Ask a workspace administrator to complete the integration setup, then try again.</p>
          </div>
        ) : (
          <p role="alert" className="mt-3 text-sm text-red-600">{authorizationIssue.message}</p>
        )
      )}

      {connection ? (
        <div className="mt-6 grid gap-5 sm:grid-cols-2">
          {needsAuthorization && (
            <div className="sm:col-span-2 rounded-lg border border-amber-200 bg-amber-50 p-4">
              <p className="text-sm text-amber-800">
                {tokenExpired
                  ? 'Your Razorpay token has expired. Reconnect to resume syncing.'
                  : 'Reconnect Razorpay to resume syncing.'}
              </p>
            </div>
          )}
          <div>
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
              Razorpay account ID
            </p>
            <p className="mt-1 break-all text-sm font-medium text-slate-900">
              {connection.externalAccountId || 'Not available'}
            </p>
            {isFixtureRazorpayAccount(connection.externalAccountId) && (
              <div className="mt-2">
                <span className="rounded-full border border-amber-200 bg-amber-50 px-2.5 py-1 text-xs font-semibold text-amber-800">Sandbox / Fixture</span>
                <p className="mt-2 text-xs text-slate-500">This is fixture data. Reconnect Razorpay to authorize a live account.</p>
              </div>
            )}
          </div>

          <div>
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
              Last connected
            </p>
            <p className="mt-1 text-sm text-slate-900">
              {formatDate(connection.lastConnectedAt)}
            </p>
          </div>

          <div>
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
              Last synchronized
            </p>
            <p className="mt-1 text-sm text-slate-900">
              {formatDate(connection.lastSyncedAt)}
            </p>
          </div>

          <div>
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
              Token expiry
            </p>
            <p className="mt-1 text-sm text-slate-900">
              {formatDate(connection.tokenExpiresAt)}
            </p>
          </div>

          <div className="sm:col-span-2">
            <p className="text-xs font-medium uppercase tracking-wide text-slate-500">
              Granted permissions
            </p>

            <div className="mt-2 flex flex-wrap gap-2">
              {scopes.length > 0 ? (
                scopes.map((scope, index) => (
                  <span
                    key={`${scope}-${index}`}
                    className="rounded-md bg-slate-100 px-2.5 py-1 text-xs text-slate-700"
                  >
                    {scope}
                  </span>
                ))
              ) : (
                <span className="text-sm text-slate-500">
                  No permissions available
                </span>
              )}
            </div>
          </div>
        </div>
      ) : (
        <div className="mt-6 rounded-lg border border-dashed border-slate-300 bg-slate-50 p-6 text-center">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-xl bg-blue-50 text-blue-600">
            <PlugZap size={24} />
          </div>

          <p className="mt-3 font-semibold text-slate-900">
            Razorpay is not connected
          </p>

          <p className="mt-1 text-sm text-slate-500">
            Connect your Razorpay account to synchronize payment data.
          </p>
        </div>
      )}
    </section>
  )
}
