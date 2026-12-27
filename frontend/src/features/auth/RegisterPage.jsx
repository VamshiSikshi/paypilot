import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { CheckCircle2, Copy, Check } from 'lucide-react'
import { useAuth } from './AuthContext'

export default function RegisterPage() {
  const navigate = useNavigate()
  const { register } = useAuth()

  const [formData, setFormData] = useState({
    businessName: '',
    ownerName: '',
    email: '',
    password: '',
  })

  const [error, setError] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [registrationResult, setRegistrationResult] = useState(null)
  const [copied, setCopied] = useState(false)

  function handleChange(event) {
    const { name, value } = event.target

    setFormData((previous) => ({
      ...previous,
      [name]: value,
    }))
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')

    if (formData.password.length < 8) {
      setError('Password must contain at least 8 characters.')
      return
    }

    setIsSubmitting(true)

    try {
      const response = await register(formData)

      if (!response?.merchantCode) {
        throw new Error(
          'Registration succeeded, but the Merchant Code was not returned. Please contact support before continuing.'
        )
      }

      setRegistrationResult(response)
    } catch (err) {
      setError(
        err.response?.data?.message ||
        err.response?.data?.error ||
        err.message ||
        'Registration failed. Please try again.'
      )
    } finally {
      setIsSubmitting(false)
    }
  }


async function handleCopyMerchantCode() {
  const merchantCode = registrationResult?.merchantCode

  if (!merchantCode) {
    setError('Merchant Code is unavailable.')
    return
  }

  try {
    if (navigator.clipboard && window.isSecureContext) {
      await navigator.clipboard.writeText(merchantCode)
    } else {
      const textArea = document.createElement('textarea')
      textArea.value = merchantCode
      textArea.style.position = 'fixed'
      textArea.style.left = '-9999px'

      document.body.appendChild(textArea)
      textArea.select()

      const success = document.execCommand('copy')
      document.body.removeChild(textArea)

      if (!success) {
        throw new Error('Clipboard copy failed.')
      }
    }

    setCopied(true)
    setError('')
  } catch (error) {
    setCopied(false)
    setError('Unable to copy Merchant Code. Please select and copy it manually.')
  }

  setTimeout(() => setCopied(false), 2000)
}


  const inputClass =
    'w-full rounded-lg border border-slate-300 bg-white px-4 py-3 text-sm text-slate-900 outline-none transition focus:border-blue-600 focus:ring-2 focus:ring-blue-100'

  if (registrationResult) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4 py-10">
        <div className="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
          <div className="mb-6 text-center">
            <CheckCircle2 className="mx-auto h-14 w-14 text-green-600" />

            <h1 className="mt-4 text-2xl font-bold text-slate-900">
              Registration successful!
            </h1>

            <p className="mt-2 text-sm text-slate-500">
              Your PayPilot merchant workspace has been created.
            </p>
          </div>

          <div className="rounded-xl border border-blue-200 bg-blue-50 p-5">
            <p className="text-xs font-semibold uppercase tracking-wide text-blue-700">
              Your Merchant Code
            </p>

            <p className="mt-3 break-all text-xl font-bold text-slate-900">
              {registrationResult.merchantCode}
            </p>


<button
  type="button"
  onClick={handleCopyMerchantCode}
  className="mt-5 inline-flex items-center gap-2 rounded-lg border border-blue-200 bg-white px-4 py-3 text-sm font-semibold text-blue-700 transition hover:bg-blue-100"
>
  {copied ? (
    <>
      <Check className="h-5 w-5" />
      Copied!
    </>
  ) : (
    <>
      <Copy className="h-5 w-5" />
      Copy Merchant Code
    </>
  )}
</button>

          </div>

          <div className="mt-5 rounded-lg bg-amber-50 p-4">
            <p className="text-sm font-medium text-amber-800">
              Important: Save your Merchant Code.
            </p>
            <p className="mt-1 text-xs text-amber-700">
              You will need this code along with your email and password
              whenever you sign in to PayPilot.
            </p>
          </div>

          {error && (
            <p role="alert" className="mt-4 text-sm text-red-600">
              {error}
            </p>
          )}

          <button
            type="button"
            onClick={() => navigate('/', { replace: true })}
            className="mt-6 w-full rounded-lg bg-blue-600 px-4 py-3 text-sm font-semibold text-white transition hover:bg-blue-700"
          >
            Continue to Dashboard
          </button>
        </div>
      </div>
    )
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-50 px-4 py-10">
      <div className="w-full max-w-md">

        <div className="mb-8 text-center">
          <h1 className="text-3xl font-bold tracking-tight text-slate-900">
            PayPilot
          </h1>
          <p className="mt-2 text-sm text-slate-500">
            Payment intelligence for your business
          </p>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-8 shadow-sm">
          <div className="mb-6">
            <h2 className="text-2xl font-semibold text-slate-900">
              Create your account
            </h2>
            <p className="mt-2 text-sm text-slate-500">
              Register your business to get started with PayPilot.
            </p>
          </div>

          {error && (
            <div
              role="alert"
              className="mb-5 rounded-lg border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
            >
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="space-y-5">
            <div>
              <label htmlFor="businessName" className="mb-2 block text-sm font-medium text-slate-700">
                Business name
              </label>
              <input
                id="businessName"
                name="businessName"
                type="text"
                autoComplete="organization"
                required
                maxLength={150}
                value={formData.businessName}
                onChange={handleChange}
                placeholder="Acme Technologies"
                className={inputClass}
              />
            </div>

            <div>
              <label htmlFor="ownerName" className="mb-2 block text-sm font-medium text-slate-700">
                Owner name
              </label>
              <input
                id="ownerName"
                name="ownerName"
                type="text"
                autoComplete="name"
                required
                maxLength={100}
                value={formData.ownerName}
                onChange={handleChange}
                placeholder="Your full name"
                className={inputClass}
              />
            </div>

            <div>
              <label htmlFor="email" className="mb-2 block text-sm font-medium text-slate-700">
                Business email
              </label>
              <input
                id="email"
                name="email"
                type="email"
                autoComplete="email"
                required
                maxLength={255}
                value={formData.email}
                onChange={handleChange}
                placeholder="you@company.com"
                className={inputClass}
              />
            </div>

            <div>
              <label htmlFor="password" className="mb-2 block text-sm font-medium text-slate-700">
                Password
              </label>
              <input
                id="password"
                name="password"
                type="password"
                autoComplete="new-password"
                required
                minLength={8}
                maxLength={72}
                value={formData.password}
                onChange={handleChange}
                placeholder="Minimum 8 characters"
                className={inputClass}
              />
              <p className="mt-2 text-xs text-slate-500">
                Use at least 8 characters.
              </p>
            </div>

            <button
              type="submit"
              disabled={isSubmitting}
              className="w-full rounded-lg bg-blue-600 px-4 py-3 text-sm font-semibold text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
            >
              {isSubmitting ? 'Creating account...' : 'Create account'}
            </button>
          </form>

          <div className="mt-6 border-t border-slate-100 pt-5 text-center">
            <p className="text-sm text-slate-600">
              Already have an account?{' '}
              <Link
                to="/login"
                className="font-semibold text-blue-600 hover:text-blue-700"
              >
                Sign in
              </Link>
            </p>
          </div>
        </div>

        <p className="mt-6 text-center text-xs text-slate-400">
          Secure business payment management with PayPilot.
        </p>
      </div>
    </div>
  )
}
