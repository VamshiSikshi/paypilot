import api from '../../../services/api'

export const integrationsService = {
  async getRazorpayConnection() {
    try {
      const response = await api.get('/razorpay/connection')
      return response.data
    } catch (error) {
      if (
        error.response?.status === 404 &&
        error.response?.data?.error === 'RESOURCE_NOT_FOUND'
      ) {
        return null
      }

      throw error
    }
  },

  async startRazorpayAuthorization() {
      const response = await api.post(
        '/razorpay/connection/oauth/authorize'
      )

      return response.data
    },

    async disconnectRazorpay() {
      const response = await api.delete('/razorpay/connection')
      return response.data
    },

  async disconnectRazorpay() {
    const response = await api.delete('/razorpay/connection')
    return response.data
  },
}