import { useCallback, useEffect, useMemo, useState } from 'react'
import { LifeBuoy, Search } from 'lucide-react'
import toast from 'react-hot-toast'
import { PageContainer } from '../../components/AppLayout'
import { Button, Card, cx, EmptyState, ErrorState, Input, Modal, PageHeader, PageLoader, PriorityBadge, Select, StatusBadge, Textarea } from '../../components/ui'
import { adminApi } from '../../api/services'
import { getErrorMessage } from '../../api/client'
import { formatDateTime, timeAgo, titleCase } from '../../utils/format'
import { statusOptions } from '../customer/ticketOptions'

const filters = ['ALL', 'OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED']

export default function TicketManagement() {
  const [tickets, setTickets] = useState(null)
  const [error, setError] = useState('')
  const [filter, setFilter] = useState('ALL')
  const [query, setQuery] = useState('')
  const [selected, setSelected] = useState(null)
  const [edit, setEdit] = useState({ status: 'OPEN', adminResponse: '' })
  const [saving, setSaving] = useState(false)

  const load = useCallback(async () => {
    setError('')
    try {
      setTickets(await adminApi.tickets())
    } catch (err) {
      setError(getErrorMessage(err))
    }
  }, [])

  useEffect(() => { load() }, [load])

  const visible = useMemo(() => {
    const q = query.toLowerCase()
    return (tickets || [])
      .filter((t) => filter === 'ALL' || t.status === filter)
      .filter((t) => !q || t.subject.toLowerCase().includes(q) || t.customerName.toLowerCase().includes(q)
        || t.customerEmail.toLowerCase().includes(q) || String(t.id) === q.replace('#', ''))
  }, [tickets, filter, query])

  const openTicket = (t) => {
    setSelected(t)
    setEdit({ status: t.status, adminResponse: t.adminResponse || '' })
  }

  const save = async () => {
    setSaving(true)
    try {
      const updated = await adminApi.updateTicketStatus(selected.id, edit)
      setTickets((list) => list.map((t) => (t.id === updated.id ? updated : t)))
      toast.success(`Ticket #${updated.id} updated to ${titleCase(updated.status)}`)
      setSelected(null)
    } catch (err) {
      toast.error(getErrorMessage(err))
    } finally {
      setSaving(false)
    }
  }

  return (
    <PageContainer>
      <PageHeader title="Ticket management" description="Review customer tickets, reply and update their status." />
      {error && <ErrorState message={error} onRetry={load} />}
      {!error && !tickets && <PageLoader />}
      {tickets && (
        <Card>
          <div className="flex flex-col gap-3 border-b border-slate-100 p-3 lg:flex-row lg:items-center lg:justify-between">
            <div className="flex gap-1 overflow-x-auto">
              {filters.map((f) => (
                <button key={f} onClick={() => setFilter(f)}
                  className={cx('whitespace-nowrap rounded-lg px-3 py-1.5 text-sm font-medium', filter === f ? 'bg-brand-50 text-brand-700' : 'text-slate-500 hover:bg-slate-50')}>
                  {f === 'ALL' ? 'All' : titleCase(f)}
                  <span className="ml-1 text-xs text-slate-400">{tickets.filter((t) => f === 'ALL' || t.status === f).length}</span>
                </button>
              ))}
            </div>
            <div className="w-full lg:w-72"><Input icon={Search} placeholder="Search subject, customer or #id" value={query} onChange={(e) => setQuery(e.target.value)} /></div>
          </div>
          {visible.length === 0 ? (
            <EmptyState icon={LifeBuoy} title="No tickets found" description="Try another filter or search." />
          ) : (
            <div className="overflow-x-auto">
              <table className="min-w-full text-sm">
                <thead className="bg-slate-50 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">
                  <tr><th className="px-4 py-3">Ticket</th><th className="px-4 py-3">Customer</th><th className="px-4 py-3">Category</th><th className="px-4 py-3">Priority</th><th className="px-4 py-3">Status</th><th className="px-4 py-3">Created</th></tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {visible.map((t) => (
                    <tr key={t.id} onClick={() => openTicket(t)} className="cursor-pointer hover:bg-slate-50">
                      <td className="max-w-xs px-4 py-3.5"><p className="truncate font-medium text-slate-900">#{t.id} · {t.subject}</p></td>
                      <td className="px-4 py-3.5"><p className="text-slate-900">{t.customerName}</p><p className="text-xs text-slate-500">{t.customerEmail}</p></td>
                      <td className="px-4 py-3.5 text-slate-600">{titleCase(t.category)}</td>
                      <td className="px-4 py-3.5"><PriorityBadge priority={t.priority} /></td>
                      <td className="px-4 py-3.5"><StatusBadge status={t.status} /></td>
                      <td className="whitespace-nowrap px-4 py-3.5 text-slate-500">{timeAgo(t.createdAt)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </Card>
      )}

      <Modal open={Boolean(selected)} onClose={() => setSelected(null)} title={selected ? `Ticket #${selected.id}` : ''} size="lg"
        footer={selected && (
          <>
            <Button variant="secondary" onClick={() => setSelected(null)} disabled={saving}>Cancel</Button>
            <Button onClick={save} loading={saving} disabled={selected.status === 'CLOSED'}>Save changes</Button>
          </>
        )}>
        {selected && (
          <div className="space-y-5">
            <div>
              <h3 className="text-base font-semibold text-slate-900">{selected.subject}</h3>
              <div className="mt-2 flex flex-wrap gap-1.5"><StatusBadge status={selected.status} /><PriorityBadge priority={selected.priority} /></div>
            </div>
            <dl className="grid grid-cols-2 gap-3 text-sm">
              <div><dt className="text-slate-500">Customer</dt><dd className="font-medium text-slate-900">{selected.customerName}</dd><dd className="text-xs text-slate-500">{selected.customerEmail}</dd></div>
              <div><dt className="text-slate-500">Created</dt><dd className="font-medium text-slate-900">{formatDateTime(selected.createdAt)}</dd></div>
              <div><dt className="text-slate-500">Category</dt><dd className="font-medium text-slate-900">{titleCase(selected.category)}</dd></div>
              <div><dt className="text-slate-500">Last update</dt><dd className="font-medium text-slate-900">{formatDateTime(selected.updatedAt)}</dd></div>
            </dl>
            <div>
              <p className="text-sm font-medium text-slate-700">Customer description</p>
              <p className="mt-1 whitespace-pre-wrap rounded-lg bg-slate-50 p-3 text-sm text-slate-700">{selected.description}</p>
            </div>
            {selected.status === 'CLOSED' ? (
              <p className="rounded-lg bg-slate-100 p-3 text-sm text-slate-600">This ticket is closed and can no longer be changed.</p>
            ) : (
              <>
                <Select id="status" label="Status" options={statusOptions} value={edit.status} onChange={(e) => setEdit({ ...edit, status: e.target.value })} />
                <Textarea id="adminResponse" label="Response to customer" rows={4} maxLength={5000} value={edit.adminResponse}
                  onChange={(e) => setEdit({ ...edit, adminResponse: e.target.value })} placeholder="Explain what was done or what happens next..." />
              </>
            )}
          </div>
        )}
      </Modal>
    </PageContainer>
  )
}
