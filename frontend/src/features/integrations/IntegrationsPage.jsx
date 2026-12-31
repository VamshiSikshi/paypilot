import { useEffect, useRef, useState } from 'react'
import { RefreshCw, ShieldCheck, Zap, X } from 'lucide-react'
import { useSearchParams } from 'react-router-dom'

import RazorpayConnectionCard from './components/RazorpayConnectionCard'
import { useRazorpayConnection } from './hooks/useRazorpayConnection'
import PageHeader from '../../components/ui/PageHeader'

export default function IntegrationsPage() {
  const { refetch } = useRazorpayConnection()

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
    <div className="pp-page">
      <PageHeader title="Integrations" description="Connect and manage your payment gateway integrations." />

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
        <div className="pp-card p-5">
          <Zap className="text-blue-600" size={21} />
          <h3 className="mt-3 text-sm font-semibold text-slate-900">
            Payment gateways
          </h3>
          <p className="mt-1 text-sm text-slate-500">
            Manage connected payment providers.
          </p>
        </div>

        <div className="pp-card p-5">
          <RefreshCw className="text-blue-600" size={21} />
          <h3 className="mt-3 text-sm font-semibold text-slate-900">
            Payment synchronization
          </h3>
          <p className="mt-1 text-sm text-slate-500">
            Keep your payment records synchronized.
          </p>
        </div>

        <div className="pp-card p-5">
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
