import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { homePathFor, useAuth } from '../context/AuthContext'

/**
 * Route guard. Not logged in -> /login (remembering where the user wanted to go).
 * Wrong role -> that role's own dashboard. The backend enforces the same rules; this is only for UX.
 */
export default function ProtectedRoute({ role }) {
  const { isAuthenticated, user } = useAuth()
  const location = useLocation()

  if (!isAuthenticated) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  if (role && user?.role !== role) {
    return <Navigate to={homePathFor(user)} replace />
  }
  return <Outlet />
}

export function GuestRoute() {
  const { isAuthenticated, user } = useAuth()
  return isAuthenticated ? <Navigate to={homePathFor(user)} replace /> : <Outlet />
}
