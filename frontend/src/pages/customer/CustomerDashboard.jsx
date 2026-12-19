import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, CheckCircle2, Clock, MessageSquare, MessagesSquare, PlusCircle, Ticket } from 'lucide-react'
import { PageContainer } from '../../components/AppLayout'
import { Button, Card, EmptyState, ErrorState, PageHeader, PageLoader, PriorityBadge, StatCard, StatusBadge } from '../../components/ui'
import { useAuth } from '../../context/AuthContext'
import { customerApi } from '../../api/services'
import { getErrorMessage } from '../../api/client'
import { timeAgo } from '../../utils/format'

export default function CustomerDashboard() {
  const { user } = useAuth()
  const [data, setData] = useState(null)
  const [error, setError] = useState('')

  const load = useCallback(async () => {
    setError('')
    try {
      setData(await customerApi.dashboard())
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }, [])

  useEffect(() => { load() }, [load])

  const firstName = user?.fullName?.split(' ')[0]

  return (
    <PageContainer>
      <PageHeader
        title={`Hello, ${firstName} 👋`}
        description="Ask our AI assistant anything, or raise a ticket for our support team."
        actions={(
          <>
            <Link to="/app/tickets/new"><Button variant="secondary" icon={PlusCircle}>New ticket</Button></Link>
            <Link to="/app/chat"><Button icon={MessageSquare}>Ask AI assistant</Button></Link>
          </>
        )}
      />

      {error && <ErrorState message={error} onRetry={load} />}
      {!error && !data && <PageLoader />}
      {data && (
        <>
          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <StatCard label="Conversations" value={data.totalConversations} icon={MessagesSquare} hint={`${data.totalMessages} messages exchanged`} />
            <StatCard label="Open tickets" value={data.openTickets} icon={Ticket} tone="blue" />
            <StatCard label="In progress" value={data.inProgressTickets} icon={Clock} tone="amber" />
            <StatCard label="Resolved" value={data.resolvedTickets} icon={CheckCircle2} tone="green" />
          </div>

          <Card className="mt-6 overflow-hidden bg-gradient-to-r from-brand-600 to-violet-600 p-6 text-white">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
              <div>
                <h2 className="text-lg font-semibold">Get instant answers, 24/7</h2>
                <p className="mt-1 text-sm text-brand-100">Our AI assistant answers from official company documents and shows you the source.</p>
              </div>
              <Link to="/app/chat"><Button variant="secondary" icon={ArrowRight}>Start a conversation</Button></Link>
            </div>
          </Card>

          <div className="mt-6 grid gap-6 lg:grid-cols-2">
            <Card>
              <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4">
                <h3 className="font-semibold text-slate-900">Recent tickets</h3>
                <Link to="/app/tickets" className="text-sm font-medium text-brand-600 hover:text-brand-700">View all</Link>
              </div>
              {data.recentTickets.length === 0 ? (
                <EmptyState icon={Ticket} title="No tickets yet" description="Create a ticket if you need help from our team." />
              ) : (
                <ul className="divide-y divide-slate-100">
                  {data.recentTickets.map((t) => (
                    <li key={t.id} className="flex items-center justify-between gap-3 px-5 py-3.5">
                      <div className="min-w-0">
                        <p className="truncate text-sm font-medium text-slate-900">#{t.id} · {t.subject}</p>
                        <p className="mt-0.5 text-xs text-slate-500">Updated {timeAgo(t.updatedAt)}</p>
                      </div>
                      <div className="flex shrink-0 gap-1.5"><PriorityBadge priority={t.priority} /><StatusBadge status={t.status} /></div>
                    </li>
                  ))}
                </ul>
              )}
            </Card>

            <Card>
              <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4">
                <h3 className="font-semibold text-slate-900">Recent conversations</h3>
                <Link to="/app/history" className="text-sm font-medium text-brand-600 hover:text-brand-700">View all</Link>
              </div>
              {data.recentConversations.length === 0 ? (
                <EmptyState icon={MessageSquare} title="No conversations yet" description="Your chats with the AI assistant will appear here." />
              ) : (
                <ul className="divide-y divide-slate-100">
                  {data.recentConversations.map((c) => (
                    <li key={c.id}>
                      <Link to={`/app/chat/${c.id}`} className="flex items-center justify-between gap-3 px-5 py-3.5 hover:bg-slate-50">
                        <div className="flex min-w-0 items-center gap-3">
                          <MessageSquare className="h-4 w-4 shrink-0 text-brand-600" />
                          <p className="truncate text-sm font-medium text-slate-900">{c.title}</p>
                        </div>
                        <span className="shrink-0 text-xs text-slate-500">{timeAgo(c.updatedAt)}</span>
                      </Link>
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
