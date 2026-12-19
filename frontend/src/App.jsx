import { Navigate, Route, Routes } from 'react-router-dom'
import AppLayout from './components/AppLayout'
import ProtectedRoute, { GuestRoute } from './components/ProtectedRoute'
import Landing from './pages/Landing'
import Login from './pages/Login'
import Register from './pages/Register'
import NotFound from './pages/NotFound'
import Profile from './pages/Profile'
import CustomerDashboard from './pages/customer/CustomerDashboard'
import Chat from './pages/customer/Chat'
import ConversationHistory from './pages/customer/ConversationHistory'
import CreateTicket from './pages/customer/CreateTicket'
import MyTickets from './pages/customer/MyTickets'
import AdminDashboard from './pages/admin/AdminDashboard'
import Documents from './pages/admin/Documents'
import TicketManagement from './pages/admin/TicketManagement'
import UserManagement from './pages/admin/UserManagement'

/** All client-side routes. Customer pages live under /app, admin pages under /admin. */
export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Landing />} />

      <Route element={<GuestRoute />}>
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />
      </Route>

      <Route element={<ProtectedRoute role="CUSTOMER" />}>
        <Route path="/app" element={<AppLayout />}>
          <Route index element={<Navigate to="dashboard" replace />} />
          <Route path="dashboard" element={<CustomerDashboard />} />
          <Route path="chat" element={<Chat />} />
          <Route path="chat/:conversationId" element={<Chat />} />
          <Route path="history" element={<ConversationHistory />} />
          <Route path="tickets" element={<MyTickets />} />
          <Route path="tickets/new" element={<CreateTicket />} />
          <Route path="profile" element={<Profile />} />
        </Route>
      </Route>

      <Route element={<ProtectedRoute role="ADMIN" />}>
        <Route path="/admin" element={<AppLayout />}>
          <Route index element={<Navigate to="dashboard" replace />} />
          <Route path="dashboard" element={<AdminDashboard />} />
          <Route path="tickets" element={<TicketManagement />} />
          <Route path="documents" element={<Documents />} />
          <Route path="users" element={<UserManagement />} />
          <Route path="profile" element={<Profile />} />
        </Route>
      </Route>

      <Route path="*" element={<NotFound />} />
    </Routes>
  )
}
