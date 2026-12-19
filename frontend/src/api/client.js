import axios from 'axios'

export const TOKEN_KEY = 'intelliassist.token'
export const USER_KEY = 'intelliassist.user'

/**
 * One shared Axios instance for the whole app.
 * - baseURL points at the Spring Boot API (configurable with VITE_API_BASE_URL)
 * - a request interceptor attaches "Authorization: Bearer <jwt>" to every call
 * - a response interceptor logs the user out when the backend answers 401 (token expired/invalid)
 */
const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
  timeout: 120000, // AI answers and PDF indexing can take a while
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

let unauthorizedHandler = null
export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler
}

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const isAuthCall = error.config?.url?.startsWith('/auth/')
    if (error.response?.status === 401 && !isAuthCall && unauthorizedHandler) {
      unauthorizedHandler()
    }
    return Promise.reject(error)
  },
)

/** Turns any Axios error into a human-readable message (uses the backend's ApiError.message). */
export function getErrorMessage(error, fallback = 'Something went wrong. Please try again.') {
  if (!error?.response) {
    if (error?.code === 'ECONNABORTED') return 'The request timed out. Please try again.'
    return 'Cannot reach the server. Is the backend running on port 8080?'
  }
  return error.response.data?.message || fallback
}

/** Field-level validation errors from a 400 response: { email: "Email must be valid", ... } */
export function getFieldErrors(error) {
  return error?.response?.data?.fieldErrors || {}
}

export default api
