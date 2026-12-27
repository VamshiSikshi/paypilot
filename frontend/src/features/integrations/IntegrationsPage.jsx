import { useEffect, useRef, useState } from 'react'
import { RefreshCw, ShieldCheck, Zap, X } from 'lucide-react'
import { useSearchParams } from 'react-router-dom'

import RazorpayConnectionCard from './components/RazorpayConnectionCard'
import { useRazorpayConnection } from './hooks/useRazorpayConnection'

export default function IntegrationsPage() {
  const { refetch, isFetching } = useRazorpayConnection()

  const [searchParams, setSearchParams] = useSearchParams()
  const [notice, setNotice] = useState(null)

  const callbackProcessed = useRef(false)
    useEffect(() => {
      const connectionStatus = searchParams.get('connection')

      if (!connectionStatus) {
        callbackProcessed.current = false
        return
      }

      if (callbackProcessed.current) return

      callbackProcessed.current = true

      async function handleCallback() {
        if (connectionStatus === 'success') {
          const result = await refetch()

          if (result.data) {
            setNotice({
              type: 'success',
              message: 'Razorpay has been connected successfully.',
            })
          } else {
            setNotice({
              type: 'error',
              message:
                'The callback completed, but no active Razorpay connection was found.',
            })
          }
        } else if (connectionStatus === 'error') {
          setNotice({
            type: 'error',
            message:
              'Razorpay authorization failed. Please try connecting again.',
          })
        }

        const updatedParams = new URLSearchParams(searchParams)
        updatedParams.delete('connection')

        setSearchParams(updatedParams, { replace: true })
      }

      handleCallback().catch(() => {
        setNotice({
          type: 'error',
          message: 'Unable to verify the Razorpay connection. Please refresh.',
        })

        const updatedParams = new URLSearchParams(searchParams)
        updatedParams.delete('connection')

        setSearchParams(updatedParams, { replace: true })
      })
    }, [searchParams, setSearchParams, refetch])


  return (
    <div className="mx-auto w-full max-w-[1600px] space-y-6 px-5 py-6 sm:px-7 lg:px-10 2xl:px-12">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Integrations
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Connect and manage your payment gateway integrations.
          </p>
        </div>

        <button
          type="button"
          onClick={() => refetch()}
          disabled={isFetching}
          className="inline-flex items-center justify-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-medium text-slate-700 shadow-sm transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-50"
        >
          <RefreshCw
            size={16}
            className={isFetching ? 'animate-spin' : ''}
          />
          Refresh status
        </button>
      </div>

      {notice && (
        <div
          role={notice.type === 'error' ? 'alert' : 'status'}
          className={`flex items-start justify-between gap-3 rounded-lg border p-4 ${
            notice.type === 'success'
              ? 'border-green-200 bg-green-50 text-green-800'
              : 'border-red-200 bg-red-50 text-red-800'
          }`}
        >
          <p className="text-sm font-medium">{notice.message}</p>

          <button
            type="button"
            onClick={() => setNotice(null)}
            aria-label="Dismiss notification"
            className="shrink-0 rounded p-1 transition hover:bg-black/5"
          >
            <X size={16} />
          </button>
        </div>
      )}

      <div className="grid gap-4 sm:grid-cols-3">
        <div className="rounded-xl border border-slate-200 bg-white p-5">
          <Zap className="text-blue-600" size={21} />
          <h3 className="mt-3 text-sm font-semibold text-slate-900">
            Payment gateways
          </h3>
          <p className="mt-1 text-sm text-slate-500">
            Manage connected payment providers.
          </p>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-5">
          <RefreshCw className="text-blue-600" size={21} />
          <h3 className="mt-3 text-sm font-semibold text-slate-900">
            Payment synchronization
          </h3>
          <p className="mt-1 text-sm text-slate-500">
            Keep your payment records synchronized.
          </p>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-5">
          <ShieldCheck className="text-blue-600" size={21} />
          <h3 className="mt-3 text-sm font-semibold text-slate-900">
            Secure connection
          </h3>
          <p className="mt-1 text-sm text-slate-500">
            Credentials remain securely managed by the backend.
          </p>
        </div>
      </div>

      <RazorpayConnectionCard />
    </div>
  )
}
