import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { authApi } from '../api/services'
import { setUnauthorizedHandler, TOKEN_KEY, USER_KEY } from '../api/client'

const AuthContext = createContext(null)

/** Reads the "exp" claim from the JWT payload (base64url JSON) to know if it has expired. */
function isTokenExpired(token) {
  try {
    const payload = JSON.parse(atob(token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')))
    return payload.exp * 1000 < Date.now()
  } catch {
    return true
  }
}

function loadSession() {
  const token = localStorage.getItem(TOKEN_KEY)
  const user = localStorage.getItem(USER_KEY)
  if (!token || !user || isTokenExpired(token)) {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
    return { token: null, user: null }
  }
  try {
    return { token, user: JSON.parse(user) }
  } catch {
    return { token: null, user: null }
  }
}

/**
 * Global authentication state (React Context).
 * Any component can call useAuth() to get { user, login, register, logout, ... }.
 */
export function AuthProvider({ children }) {
  const [session, setSession] = useState(loadSession)

  const saveSession = useCallback((auth) => {
    localStorage.setItem(TOKEN_KEY, auth.token)
    localStorage.setItem(USER_KEY, JSON.stringify(auth.user))
    setSession({ token: auth.token, user: auth.user })
    return auth.user
  }, [])

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
    setSession({ token: null, user: null })
  }, [])

  const login = useCallback(async (email, password) => saveSession(await authApi.login({ email, password })), [saveSession])
  const register = useCallback(async (data) => saveSession(await authApi.register(data)), [saveSession])

  const updateUser = useCallback((user) => {
    localStorage.setItem(USER_KEY, JSON.stringify(user))
    setSession((s) => ({ ...s, user }))
  }, [])

  // If any API call returns 401, the token is no longer valid: log out.
  useEffect(() => {
    setUnauthorizedHandler(() => logout())
    return () => setUnauthorizedHandler(null)
  }, [logout])

  const value = useMemo(() => ({
    user: session.user,
    token: session.token,
    isAuthenticated: Boolean(session.token),
    isAdmin: session.user?.role === 'ADMIN',
    login,
    register,
    logout,
    updateUser,
  }), [session, login, register, logout, updateUser])

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>')
  return ctx
}

export function homePathFor(user) {
  return user?.role === 'ADMIN' ? '/admin/dashboard' : '/app/dashboard'
}
