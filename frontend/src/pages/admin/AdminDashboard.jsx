import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { AlertTriangle, BookOpen, CheckCircle2, Clock, Database, LifeBuoy, MessagesSquare, Users } from 'lucide-react'
import { PageContainer } from '../../components/AppLayout'
import { Card, EmptyState, ErrorState, PageHeader, PageLoader, PriorityBadge, StatCard, StatusBadge } from '../../components/ui'
import { adminApi } from '../../api/services'
import { getErrorMessage } from '../../api/client'
import { timeAgo } from '../../utils/format'

function TicketBreakdown({ data }) {
  const rows = [
    { label: 'Open', value: data.openTickets, color: 'bg-blue-500' },
    { label: 'In progress', value: data.inProgressTickets, color: 'bg-amber-500' },
    { label: 'Resolved', value: data.resolvedTickets, color: 'bg-emerald-500' },
    { label: 'Closed', value: data.closedTickets, color: 'bg-slate-400' },
  ]
  const total = Math.max(1, data.totalTickets)
  return (
    <Card className="p-5">
      <h3 className="font-semibold text-slate-900">Ticket status</h3>
      <div className="mt-4 flex h-3 overflow-hidden rounded-full bg-slate-100">
        {rows.map((r) => <div key={r.label} className={r.color} style={{ width: `${(r.value / total) * 100}%` }} />)}
      </div>
      <ul className="mt-5 space-y-3">
        {rows.map((r) => (
          <li key={r.label} className="flex items-center justify-between text-sm">
            <span className="flex items-center gap-2 text-slate-600"><span className={`h-2.5 w-2.5 rounded-full ${r.color}`} />{r.label}</span>
            <span className="font-semibold text-slate-900">{r.value} <span className="font-normal text-slate-400">({Math.round((r.value / total) * 100)}%)</span></span>
          </li>
        ))}
      </ul>
    </Card>
  )
}

export default function AdminDashboard() {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')

  const load = useCallback(async () => {
    setError('')
    try {
      setData(await adminApi.dashboard())
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }, [])

  useEffect(() => { load() }, [load])

  return (
    <PageContainer>
      <PageHeader title="Admin dashboard" description="Overview of customers, support tickets and the AI knowledge base." />
      {error && <ErrorState message={error} onRetry={load} />}
      {!error && !data && <PageLoader />}
      {data && (
        <>
          {!data.aiConfigured && (
            <div className="mb-6 flex items-start gap-3 rounded-xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
              <AlertTriangle className="mt-0.5 h-5 w-5 shrink-0" />
              <p><strong>AI is not configured.</strong> Set <code>GEMINI_API_KEY</code> in <code>backend/.env</code> and restart the backend to enable the assistant and document indexing.</p>
            </div>
          )}
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard label="Customers" value={data.totalCustomers} icon={Users} hint={`+${data.newCustomersLast7Days} in the last 7 days`} />
            <StatCard label="Open tickets" value={data.openTickets} icon={LifeBuoy} tone="blue" hint={`${data.totalTickets} tickets in total`} />
            <StatCard label="In progress" value={data.inProgressTickets} icon={Clock} tone="amber" />
            <StatCard label="Resolved" value={data.resolvedTickets} icon={CheckCircle2} tone="green" />
            <StatCard label="Knowledge documents" value={data.readyDocuments} icon={BookOpen} tone="violet" hint={`${data.totalDocuments} uploaded`} />
            <StatCard label="Indexed chunks" value={data.totalChunks} icon={Database} tone="slate" hint="Searchable text passages" />
            <StatCard label="AI conversations" value={data.totalConversations} icon={MessagesSquare} tone="brand" />
            <StatCard label="AI status" value={data.aiConfigured ? 'Online' : 'Offline'} icon={data.aiConfigured ? CheckCircle2 : AlertTriangle} tone={data.aiConfigured ? 'green' : 'amber'} hint="Gemini API connection" />
          </div>

          <div className="mt-6 grid gap-6 lg:grid-cols-3">
            <TicketBreakdown data={data} />
            <Card className="lg:col-span-2">
              <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4">
                <h3 className="font-semibold text-slate-900">Latest tickets</h3>
                <Link to="/admin/tickets" className="text-sm font-medium text-brand-600 hover:text-brand-700">Manage tickets</Link>
              </div>
              {data.recentTickets.length === 0 ? (
                <EmptyState icon={LifeBuoy} title="No tickets yet" description="New customer tickets will appear here." />
              ) : (
                <ul className="divide-y divide-slate-100">
                  {data.recentTickets.map((t) => (
                    <li key={t.id} className="flex items-center justify-between gap-3 px-5 py-3.5">
                      <div className="min-w-0">
                        <p className="truncate text-sm font-medium text-slate-900">#{t.id} · {t.subject}</p>
                        <p className="mt-0.5 text-xs text-slate-500">{t.customerName} · {timeAgo(t.createdAt)}</p>
                      </div>
                      <div className="flex shrink-0 gap-1.5"><PriorityBadge priority={t.priority} /><StatusBadge status={t.status} /></div>
                    </li>
                  ))}
                </ul>
              )}
            </Card>
          </div>
        </>
      )}
    </PageContainer>
  )
}
