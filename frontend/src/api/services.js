import api from './client'

// Each function maps 1:1 to a Spring Boot endpoint and returns the JSON body (response.data).

export const authApi = {
  login: (credentials) => api.post('/auth/login', credentials).then((r) => r.data),
  register: (data) => api.post('/auth/register', data).then((r) => r.data),
}

export const userApi = {
  me: () => api.get('/users/me').then((r) => r.data),
  update: (data) => api.put('/users/me', data).then((r) => r.data),
  changePassword: (data) => api.put('/users/me/password', data),
}

export const customerApi = {
  dashboard: () => api.get('/customer/dashboard').then((r) => r.data),
}

export const chatApi = {
  ask: (message, conversationId) => api.post('/chat', { message, conversationId }).then((r) => r.data),
  conversations: () => api.get('/conversations').then((r) => r.data),
  messages: (id) => api.get(`/conversations/${id}/messages`).then((r) => r.data),
  remove: (id) => api.delete(`/conversations/${id}`),
}

export const ticketApi = {
  create: (data) => api.post('/tickets', data).then((r) => r.data),
  mine: () => api.get('/tickets').then((r) => r.data),
  get: (id) => api.get(`/tickets/${id}`).then((r) => r.data),
  close: (id) => api.patch(`/tickets/${id}/close`).then((r) => r.data),
}

export const adminApi = {
  dashboard: () => api.get('/admin/dashboard').then((r) => r.data),
  users: () => api.get('/admin/users').then((r) => r.data),
  tickets: (status) => api.get('/admin/tickets', { params: status ? { status } : {} }).then((r) => r.data),
  updateTicketStatus: (id, data) => api.patch(`/admin/tickets/${id}/status`, data).then((r) => r.data),
  documents: () => api.get('/admin/documents').then((r) => r.data),
  uploadDocument: (file, title, onUploadProgress) => {
    const form = new FormData()
    form.append('file', file)
    if (title) form.append('title', title)
    return api.post('/admin/documents', form, { onUploadProgress }).then((r) => r.data)
  },
  deleteDocument: (id) => api.delete(`/admin/documents/${id}`),
}
