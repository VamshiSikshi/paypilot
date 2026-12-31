import api from '../../services/api'

export const dashboardService = {
  async getOverview() {
    const response = await api.get('/dashboard/overview')
    return response.data
  },
  async getAnalyticsSummary() {
    const response = await api.get('/ai/analytics/summary')
    return response.data
  },
}
