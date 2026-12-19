import { useEffect, useRef, useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import {
  BookOpen, ChevronDown, History, LayoutDashboard, LifeBuoy, LogOut, Menu, MessageSquare,
  PlusCircle, Ticket, User, Users, X,
} from 'lucide-react'
import toast from 'react-hot-toast'
import Logo from './Logo'
import { cx } from './ui'
import { useAuth } from '../context/AuthContext'
import { initials } from '../utils/format'

const customerNav = [
  { to: '/app/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/app/chat', label: 'AI Assistant', icon: MessageSquare },
  { to: '/app/history', label: 'Conversations', icon: History },
  { to: '/app/tickets/new', label: 'New Ticket', icon: PlusCircle },
  { to: '/app/tickets', label: 'My Tickets', icon: Ticket, end: true },
  { to: '/app/profile', label: 'Profile', icon: User },
]

const adminNav = [
  { to: '/admin/dashboard', label: 'Dashboard', icon: LayoutDashboard },
  { to: '/admin/tickets', label: 'Tickets', icon: LifeBuoy },
  { to: '/admin/documents', label: 'Knowledge Base', icon: BookOpen },
  { to: '/admin/users', label: 'Customers', icon: Users },
  { to: '/admin/profile', label: 'Profile', icon: User },
]

function SidebarContent({ nav, isAdmin, onNavigate }) {
  return (
    <div className="flex h-full flex-col">
      <div className="flex h-16 items-center px-5">
        <Logo light />
      </div>
      <div className="px-5 pb-2 pt-4 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
        {isAdmin ? 'Admin console' : 'Customer portal'}
      </div>
      <nav className="flex-1 space-y-1 px-3">
        {nav.map(({ to, label, icon: Icon, end }) => (
          <NavLink
            key={to}
            to={to}
            end={end}
            onClick={onNavigate}
            className={({ isActive }) => cx(
              'flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors',
              isActive ? 'bg-white/10 text-white' : 'text-slate-400 hover:bg-white/5 hover:text-white',
            )}
          >
            <Icon className="h-[18px] w-[18px]" />
            {label}
          </NavLink>
        ))}
      </nav>
      <div className="m-3 rounded-lg border border-white/10 bg-white/5 p-3 text-xs text-slate-400">
        <p className="font-medium text-slate-200">Powered by Gemini + RAG</p>
        <p className="mt-1">Answers are grounded in your knowledge base documents.</p>
      </div>
    </div>
  )
}

function UserMenu() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const ref = useRef(null)

  useEffect(() => {
    const onClick = (e) => ref.current && !ref.current.contains(e.target) && setOpen(false)
    document.addEventListener('mousedown', onClick)
    return () => document.removeEventListener('mousedown', onClick)
  }, [])

  const handleLogout = () => {
    logout()
    toast.success('You have been logged out')
    navigate('/login')
  }

  return (
    <div className="relative" ref={ref}>
      <button onClick={() => setOpen((o) => !o)} className="flex items-center gap-2 rounded-lg p-1.5 hover:bg-slate-100">
        <div className="flex h-8 w-8 items-center justify-center rounded-full bg-brand-600 text-xs font-semibold text-white">
          {initials(user?.fullName)}
        </div>
        <div className="hidden text-left sm:block">
          <p className="text-sm font-medium leading-tight text-slate-900">{user?.fullName}</p>
          <p className="text-xs leading-tight text-slate-500">{user?.role === 'ADMIN' ? 'Administrator' : 'Customer'}</p>
        </div>
        <ChevronDown className="h-4 w-4 text-slate-400" />
      </button>
      {open && (
        <div className="absolute right-0 z-30 mt-2 w-56 animate-fade-in rounded-lg border border-slate-200 bg-white py-1 shadow-lg">
          <div className="border-b border-slate-100 px-4 py-2.5">
            <p className="truncate text-sm font-medium text-slate-900">{user?.fullName}</p>
            <p className="truncate text-xs text-slate-500">{user?.email}</p>
          </div>
          <button
            onClick={() => { setOpen(false); navigate(user?.role === 'ADMIN' ? '/admin/profile' : '/app/profile') }}
            className="flex w-full items-center gap-2 px-4 py-2 text-sm text-slate-700 hover:bg-slate-50"
          >
            <User className="h-4 w-4" /> Profile
          </button>
          <button onClick={handleLogout} className="flex w-full items-center gap-2 px-4 py-2 text-sm text-red-600 hover:bg-red-50">
            <LogOut className="h-4 w-4" /> Log out
          </button>
        </div>
      )}
    </div>
  )
}

/** Shell for every logged-in page: dark sidebar + top bar + page content (<Outlet/>). */
export default function AppLayout() {
  const { isAdmin } = useAuth()
  const [mobileOpen, setMobileOpen] = useState(false)
  const location = useLocation()
  const nav = isAdmin ? adminNav : customerNav
  const current = nav.find((n) => location.pathname.startsWith(n.to))

  return (
    <div className="flex h-full">
      <aside className="hidden w-64 shrink-0 bg-slate-900 lg:block">
        <SidebarContent nav={nav} isAdmin={isAdmin} />
      </aside>

      {mobileOpen && (
        <div className="fixed inset-0 z-40 lg:hidden">
          <div className="absolute inset-0 bg-slate-900/50" onClick={() => setMobileOpen(false)} />
          <aside className="relative h-full w-64 animate-fade-in bg-slate-900">
            <button onClick={() => setMobileOpen(false)} className="absolute right-3 top-4 rounded p-1 text-slate-400 hover:text-white" aria-label="Close menu">
              <X className="h-5 w-5" />
            </button>
            <SidebarContent nav={nav} isAdmin={isAdmin} onNavigate={() => setMobileOpen(false)} />
          </aside>
        </div>
      )}

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="flex h-16 shrink-0 items-center justify-between border-b border-slate-200 bg-white px-4 sm:px-6">
          <div className="flex items-center gap-3">
            <button onClick={() => setMobileOpen(true)} className="rounded-md p-1.5 text-slate-500 hover:bg-slate-100 lg:hidden" aria-label="Open menu">
              <Menu className="h-5 w-5" />
            </button>
            <span className="text-sm font-medium text-slate-500">{current?.label}</span>
          </div>
          <UserMenu />
        </header>
        <main className="min-h-0 flex-1 overflow-y-auto">
          <Outlet />
        </main>
      </div>
    </div>
  )
}

export function PageContainer({ children, className }) {
  return <div className={cx('mx-auto w-full max-w-7xl p-4 sm:p-6 lg:p-8', className)}>{children}</div>
}
