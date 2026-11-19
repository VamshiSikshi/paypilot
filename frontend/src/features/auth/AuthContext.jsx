import {
  createContext,
  useContext,
  useEffect,
  useState,
} from 'react'

import { authService } from './authService'
import { tokenStorage } from '../../lib/tokenStorage'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [isLoading, setIsLoading] = useState(true)

  useEffect(() => {
    async function initializeAuth() {
      const token = tokenStorage.get()

      if (!token) {
        setIsLoading(false)
        return
      }

      try {
        const currentUser = await authService.getCurrentUser()
        setUser(currentUser)
      } catch {
        tokenStorage.clear()
        setUser(null)
      } finally {
        setIsLoading(false)
      }
    }

    initializeAuth()
  }, [])

  async function register(registrationData) {
    const response = await authService.register(registrationData)

    if (!response.accessToken || !response.user) {
      throw new Error('Registration authentication data was not returned.')
    }

    tokenStorage.set(response.accessToken)
    setUser(response.user)

    return response.user
  }

  async function login(credentials) {
    const response = await authService.login(credentials)

    if (!response.accessToken) {
      throw new Error('Authentication token was not returned.')
    }

    tokenStorage.set(response.accessToken)
    setUser(response.user)

    return response.user
  }

  function logout() {
    tokenStorage.clear()
    setUser(null)
  }

  return (
    <AuthContext.Provider
      value={{
        user,
        isLoading,
        isAuthenticated: Boolean(user),
        register,
        login,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth() {
  const context = useContext(AuthContext)

  if (!context) {
    throw new Error('useAuth must be used inside AuthProvider')
  }

  return context
}
