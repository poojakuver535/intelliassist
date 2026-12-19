import { useCallback, useEffect, useMemo, useState } from 'react'
import { Search, Users } from 'lucide-react'
import { PageContainer } from '../../components/AppLayout'
import { Card, EmptyState, ErrorState, Input, PageHeader, PageLoader } from '../../components/ui'
import { adminApi } from '../../api/services'
import { getErrorMessage } from '../../api/client'
import { formatDate, initials } from '../../utils/format'

export default function UserManagement() {
  const [users, setUsers] = useState(null)
  const [error, setError] = useState('')
  const [query, setQuery] = useState('')

  const load = useCallback(async () => {
    setError('')
    try {
      setUsers(await adminApi.users())
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }, [])

  useEffect(() => { load() }, [load])

  const visible = useMemo(() => {
    const q = query.toLowerCase()
    return (users || []).filter((u) => !q || u.fullName.toLowerCase().includes(q) || u.email.toLowerCase().includes(q)
      || (u.company || '').toLowerCase().includes(q))
  }, [users, query])

  return (
    <PageContainer>
      <PageHeader title="Customers" description="Everyone who has registered on the platform." />
      {error && <ErrorState message={error} onRetry={load} />}
      {!error && !users && <PageLoader />}
      {users && (
        <Card>
          <div className="flex items-center justify-between gap-3 border-b border-slate-100 p-3">
            <div className="w-full max-w-sm"><Input icon={Search} placeholder="Search name, email or company" value={query} onChange={(e) => setQuery(e.target.value)} /></div>
            <span className="hidden text-sm text-slate-500 sm:block">{users.length} customers</span>
          </div>
          {visible.length === 0 ? (
            <EmptyState icon={Users} title={query ? 'No matching customers' : 'No customers yet'} description={query ? 'Try a different search.' : 'Registered customers will appear here.'} />
          ) : (
            <div className="overflow-x-auto">
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr><th className="px-4 py-3">Customer</th><th className="px-4 py-3">Company</th><th className="px-4 py-3">Phone</th><th className="px-4 py-3">Tickets</th><th className="px-4 py-3">AI chats</th><th className="px-4 py-3">Joined</th></tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {visible.map((u) => (
                    <tr key={u.id} className="hover:bg-slate-50">
                      <td className="px-4 py-3.5">
                        <div className="flex items-center gap-3">
                          <div className="flex h-9 w-9 items-center justify-center rounded-full bg-brand-100 text-xs font-semibold text-brand-700">{initials(u.fullName)}</div>
                          <div><p className="font-medium text-slate-900">{u.fullName}</p><p className="text-xs text-slate-500">{u.email}</p></div>
                        </div>
                      </td>
                      <td className="px-4 py-3.5 text-slate-600">{u.company || '-'}</td>
                      <td className="px-4 py-3.5 text-slate-600">{u.phone || '-'}</td>
                      <td className="px-4 py-3.5 font-medium text-slate-900">{u.ticketCount}</td>
                      <td className="px-4 py-3.5 font-medium text-slate-900">{u.conversationCount}</td>
                      <td className="whitespace-nowrap px-4 py-3.5 text-slate-500">{formatDate(u.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}
    </PageContainer>
  )
}
