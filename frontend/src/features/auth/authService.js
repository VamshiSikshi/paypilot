import api from '../../services/api'

export const authService = {
  async register(registrationData) {
    const response = await api.post('/auth/register', registrationData)
    return response.data
  },

  async login(credentials) {
    const response = await api.post('/auth/login', credentials)
    return response.data
  },

  async getCurrentUser() {
    const response = await api.get('/auth/me')
    return response.data
  },
}