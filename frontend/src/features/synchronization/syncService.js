import api from '../../services/api'

export const syncService = {
  async getSyncJobs() {
    const response = await api.get('/sync/jobs')
    return response.data
  },
}
