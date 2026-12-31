import axios from 'axios'
import { tokenStorage } from '../lib/tokenStorage'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  headers: {
    'Content-Type': 'application/json',
  },
})

api.interceptors.request.use((config) => {
  const token = tokenStorage.get()

  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }

  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status
    const isOAuthAuthorize = /\/oauth\/authorize(?:[?#]|$)/.test(
      error.config?.url || '',
    )

    if (status === 401 && !isOAuthAuthorize) {
      tokenStorage.clear()
    } else if (status === 429) {
      const retryAfterHeader = error.response?.headers?.['retry-after']
      const retryAfterSeconds = retryAfterHeader ? Number(retryAfterHeader) : null
      error.retryAfterSeconds =
        Number.isFinite(retryAfterSeconds) && retryAfterSeconds > 0
          ? retryAfterSeconds
          : null
      error.userMessage =
        (error.retryAfterSeconds
          ? `Too many requests. Please wait ${error.retryAfterSeconds}s and try again.`
          : error.response?.data?.message ||
            'Too many requests. Please wait a moment and try again.')
    }

    return Promise.reject(error)
  },
)

export default api
