import api from '../../services/api'

export const paymentsService = {
  async getPayments({
    page = 0,
    size = 10,
    status,
    from,
    to,
  } = {}) {
    const params = {
      page,
      size,
    }

    if (status) params.status = status
    if (from) params.from = from
    if (to) params.to = to

    const response = await api.get('/payments', { params })

    return response.data
  },

  async getPayment(paymentId) {
    const response = await api.get(`/payments/${paymentId}`)
    return response.data
  },
}